package com.energytrading.service;

import com.energytrading.entity.EnergyPrice;
import com.energytrading.entity.TradingSignal;
import com.energytrading.kafka.PriceTickEvent;
import com.energytrading.repository.EnergyPriceRepository;
import com.energytrading.repository.TradingSignalRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import io.micrometer.core.instrument.simple.SimpleMeterRegistry;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.*;

@ExtendWith(MockitoExtension.class)
@DisplayName("PriceIngestionService")
class PriceIngestionServiceTest {

    @Mock EnergyPriceRepository   priceRepository;
    @Mock TradingSignalRepository signalRepository;
    @Spy  MeterRegistry           meterRegistry = new SimpleMeterRegistry();

    @InjectMocks
    PriceIngestionService service;

    private static final String INSTRUMENT = "DE_BASELOAD_H1";

    @BeforeEach
    void init() {
        // @PostConstruct doesn't run in @ExtendWith(MockitoExtension) — call manually
        service.initMetrics();
    }

    private PriceTickEvent tickAt(double price) {
        return new PriceTickEvent(
                INSTRUMENT,
                BigDecimal.valueOf(price),
                "EPEX_SPOT",
                BigDecimal.valueOf(500),
                LocalDateTime.now()
        );
    }

    // ─── Price persistence ───────────────────────────────────────────────────

    @Nested
    @DisplayName("price persistence")
    class Persistence {

        @Test
        @DisplayName("always saves the raw price tick regardless of signal")
        void alwaysSavesPrice() {
            given(priceRepository.save(any())).willAnswer(i -> i.getArgument(0));
            given(priceRepository.findAveragePriceSince(eq(INSTRUMENT), any()))
                    .willReturn(Optional.of(80.0));

            service.ingest(tickAt(80.0));

            then(priceRepository).should(times(1)).save(any(EnergyPrice.class));
        }

        @Test
        @DisplayName("does not generate a signal when no historical average exists yet")
        void noSignalWithoutHistory() {
            given(priceRepository.save(any())).willAnswer(i -> i.getArgument(0));
            given(priceRepository.findAveragePriceSince(eq(INSTRUMENT), any()))
                    .willReturn(Optional.empty());

            service.ingest(tickAt(50.0));

            then(signalRepository).should(never()).save(any());
        }
    }

    // ─── Signal detection — BUY ──────────────────────────────────────────────

    @Nested
    @DisplayName("BUY signal detection")
    class BuySignal {

        @Test
        @DisplayName("generates BUY signal when price is 12%+ below moving average")
        void generatesBuySignal() {
            given(priceRepository.save(any())).willAnswer(i -> i.getArgument(0));
            // Moving average = 100, current = 85 → 15% below → BUY
            given(priceRepository.findAveragePriceSince(eq(INSTRUMENT), any()))
                    .willReturn(Optional.of(100.0));
            given(signalRepository.save(any())).willAnswer(i -> i.getArgument(0));

            service.ingest(tickAt(85.0));

            ArgumentCaptor<TradingSignal> captor = ArgumentCaptor.forClass(TradingSignal.class);
            then(signalRepository).should().save(captor.capture());

            TradingSignal signal = captor.getValue();
            assertThat(signal.getSignalType()).isEqualTo(TradingSignal.SignalType.BUY);
            assertThat(signal.getInstrument()).isEqualTo(INSTRUMENT);
            assertThat(signal.getRationale()).contains("below");
        }

        @Test
        @DisplayName("assigns HIGH confidence when price is 20%+ below average")
        void highConfidenceForExtremeDrops() {
            given(priceRepository.save(any())).willAnswer(i -> i.getArgument(0));
            // 100 avg, 75 current = 25% below → HIGH confidence
            given(priceRepository.findAveragePriceSince(eq(INSTRUMENT), any()))
                    .willReturn(Optional.of(100.0));
            given(signalRepository.save(any())).willAnswer(i -> i.getArgument(0));

            service.ingest(tickAt(75.0));

            ArgumentCaptor<TradingSignal> captor = ArgumentCaptor.forClass(TradingSignal.class);
            then(signalRepository).should().save(captor.capture());
            assertThat(captor.getValue().getConfidence()).isEqualTo(TradingSignal.Confidence.HIGH);
        }

        @Test
        @DisplayName("does NOT generate BUY signal when price is only 5% below average")
        void noBuySignalForSmallDrop() {
            given(priceRepository.save(any())).willAnswer(i -> i.getArgument(0));
            // 100 avg, 95 current = 5% below → no signal
            given(priceRepository.findAveragePriceSince(eq(INSTRUMENT), any()))
                    .willReturn(Optional.of(100.0));

            service.ingest(tickAt(95.0));

            then(signalRepository).should(never()).save(any());
        }
    }

    // ─── Signal detection — SELL ─────────────────────────────────────────────

    @Nested
    @DisplayName("SELL signal detection")
    class SellSignal {

        @Test
        @DisplayName("generates SELL signal when price is 12%+ above moving average")
        void generatesSellSignal() {
            given(priceRepository.save(any())).willAnswer(i -> i.getArgument(0));
            // 100 avg, 115 current = 15% above → SELL
            given(priceRepository.findAveragePriceSince(eq(INSTRUMENT), any()))
                    .willReturn(Optional.of(100.0));
            given(signalRepository.save(any())).willAnswer(i -> i.getArgument(0));

            service.ingest(tickAt(115.0));

            ArgumentCaptor<TradingSignal> captor = ArgumentCaptor.forClass(TradingSignal.class);
            then(signalRepository).should().save(captor.capture());

            TradingSignal signal = captor.getValue();
            assertThat(signal.getSignalType()).isEqualTo(TradingSignal.SignalType.SELL);
            assertThat(signal.getRationale()).contains("above");
        }

        @Test
        @DisplayName("assigns HIGH confidence when price is 20%+ above average")
        void highConfidenceForExtremeSpike() {
            given(priceRepository.save(any())).willAnswer(i -> i.getArgument(0));
            // 100 avg, 125 current = 25% above → HIGH confidence
            given(priceRepository.findAveragePriceSince(eq(INSTRUMENT), any()))
                    .willReturn(Optional.of(100.0));
            given(signalRepository.save(any())).willAnswer(i -> i.getArgument(0));

            service.ingest(tickAt(125.0));

            ArgumentCaptor<TradingSignal> captor = ArgumentCaptor.forClass(TradingSignal.class);
            then(signalRepository).should().save(captor.capture());
            assertThat(captor.getValue().getConfidence()).isEqualTo(TradingSignal.Confidence.HIGH);
        }
    }

    // ─── No signal zone ──────────────────────────────────────────────────────

    @Nested
    @DisplayName("no signal zone")
    class NoSignal {

        @Test
        @DisplayName("does not generate any signal when price is within normal range")
        void noSignalInNormalRange() {
            given(priceRepository.save(any())).willAnswer(i -> i.getArgument(0));
            // 100 avg, 102 current = 2% above → no signal
            given(priceRepository.findAveragePriceSince(eq(INSTRUMENT), any()))
                    .willReturn(Optional.of(100.0));

            service.ingest(tickAt(102.0));

            then(signalRepository).should(never()).save(any());
        }
    }
}
