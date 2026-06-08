package com.energytrading.service;

import com.energytrading.dto.response.SignalResponse;
import com.energytrading.dto.response.SignalSummaryResponse;
import com.energytrading.entity.TradingSignal;
import com.energytrading.exception.ResourceNotFoundException;
import com.energytrading.mapper.EnergyTradingMapper;
import com.energytrading.repository.TradingSignalRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("SignalService")
class SignalServiceTest {

    @Mock TradingSignalRepository signalRepository;
    @Mock EnergyTradingMapper     mapper;

    @InjectMocks SignalService signalService;

    private UUID           signalId;
    private TradingSignal  signal;
    private SignalResponse signalResponse;

    @BeforeEach
    void setUp() {
        signalId = UUID.randomUUID();

        signal = TradingSignal.builder()
                .id(signalId)
                .instrument("DE_BASELOAD_H1")
                .signalType(TradingSignal.SignalType.BUY)
                .confidence(TradingSignal.Confidence.HIGH)
                .triggerPriceEurMwh(new BigDecimal("72.50"))
                .thresholdEurMwh(new BigDecimal("88.00"))
                .rationale("Price 72.50 EUR/MWh is 17.6% below the 1h average of 88.00 EUR/MWh.")
                .acknowledged(false)
                .triggeredAt(LocalDateTime.now())
                .build();

        signalResponse = SignalResponse.builder()
                .id(signalId)
                .instrument("DE_BASELOAD_H1")
                .signalType(TradingSignal.SignalType.BUY)
                .confidence(TradingSignal.Confidence.HIGH)
                .acknowledged(false)
                .build();
    }

    @Nested
    @DisplayName("getSummary")
    class GetSummary {

        @Test
        @DisplayName("returns correct counts from repository")
        void returnsCorrectCounts() {
            given(signalRepository.countBySignalTypeAndTriggeredAtAfter(
                    eq(TradingSignal.SignalType.BUY), any())).willReturn(5L);
            given(signalRepository.countBySignalTypeAndTriggeredAtAfter(
                    eq(TradingSignal.SignalType.SELL), any())).willReturn(3L);
            given(signalRepository.countBySignalTypeAndTriggeredAtAfter(
                    eq(TradingSignal.SignalType.ALERT), any())).willReturn(1L);
            given(signalRepository.countByAcknowledgedFalse()).willReturn(4L);

            SignalSummaryResponse summary = signalService.getSummary();

            assertThat(summary.getBuySignals24h()).isEqualTo(5);
            assertThat(summary.getSellSignals24h()).isEqualTo(3);
            assertThat(summary.getAlertSignals24h()).isEqualTo(1);
            assertThat(summary.getUnacknowledgedTotal()).isEqualTo(4);
        }
    }

    @Nested
    @DisplayName("getUnacknowledgedSignals")
    class GetUnacknowledged {

        @Test
        @DisplayName("returns mapped list of unacknowledged signals")
        void returnsMappedList() {
            given(signalRepository.findAllByAcknowledgedFalseOrderByTriggeredAtDesc())
                    .willReturn(List.of(signal));
            given(mapper.toSignalResponse(signal)).willReturn(signalResponse);

            List<SignalResponse> result = signalService.getUnacknowledgedSignals();

            assertThat(result).hasSize(1);
            assertThat(result.get(0).getSignalType()).isEqualTo(TradingSignal.SignalType.BUY);
        }

        @Test
        @DisplayName("returns empty list when all signals are acknowledged")
        void returnsEmptyWhenAllAcknowledged() {
            given(signalRepository.findAllByAcknowledgedFalseOrderByTriggeredAtDesc())
                    .willReturn(List.of());

            List<SignalResponse> result = signalService.getUnacknowledgedSignals();

            assertThat(result).isEmpty();
        }
    }

    @Nested
    @DisplayName("acknowledgeSignal")
    class AcknowledgeSignal {

        @Test
        @DisplayName("acknowledges signal and returns updated response")
        void acknowledgesSignal() {
            given(signalRepository.acknowledgeSignal(signalId)).willReturn(1);
            signal.setAcknowledged(true);
            given(signalRepository.findById(signalId)).willReturn(Optional.of(signal));
            given(mapper.toSignalResponse(signal)).willReturn(signalResponse);

            SignalResponse result = signalService.acknowledgeSignal(signalId);

            assertThat(result).isNotNull();
            then(signalRepository).should().acknowledgeSignal(signalId);
        }

        @Test
        @DisplayName("throws ResourceNotFoundException when signal does not exist")
        void throwsWhenNotFound() {
            UUID unknownId = UUID.randomUUID();
            given(signalRepository.acknowledgeSignal(unknownId)).willReturn(0);

            assertThatThrownBy(() -> signalService.acknowledgeSignal(unknownId))
                    .isInstanceOf(ResourceNotFoundException.class)
                    .hasMessageContaining("TradingSignal");
        }
    }
}
