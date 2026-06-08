package com.energytrading.service;

import com.energytrading.dto.response.PagedResponse;
import com.energytrading.dto.response.SignalResponse;
import com.energytrading.dto.response.SignalSummaryResponse;
import com.energytrading.entity.TradingSignal;
import com.energytrading.exception.ResourceNotFoundException;
import com.energytrading.mapper.EnergyTradingMapper;
import com.energytrading.repository.TradingSignalRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class SignalService {

    private final TradingSignalRepository signalRepository;
    private final EnergyTradingMapper     mapper;

    public PagedResponse<SignalResponse> getAllSignals(int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return PagedResponse.of(
                signalRepository.findAllByOrderByTriggeredAtDesc(pageable)
                        .map(mapper::toSignalResponse)
        );
    }

    public PagedResponse<SignalResponse> getSignalsByInstrument(String instrument, int page, int size) {
        Pageable pageable = PageRequest.of(page, size);
        return PagedResponse.of(
                signalRepository.findAllByInstrumentOrderByTriggeredAtDesc(instrument, pageable)
                        .map(mapper::toSignalResponse)
        );
    }

    public List<SignalResponse> getUnacknowledgedSignals() {
        return signalRepository.findAllByAcknowledgedFalseOrderByTriggeredAtDesc()
                .stream()
                .map(mapper::toSignalResponse)
                .toList();
    }

    /**
     * Returns a summary for the dashboard header:
     * counts of each signal type in the last 24 hours,
     * and total unacknowledged signals.
     */
    public SignalSummaryResponse getSummary() {
        LocalDateTime since24h = LocalDateTime.now().minusHours(24);
        return SignalSummaryResponse.builder()
                .buySignals24h(signalRepository.countBySignalTypeAndTriggeredAtAfter(
                        TradingSignal.SignalType.BUY, since24h))
                .sellSignals24h(signalRepository.countBySignalTypeAndTriggeredAtAfter(
                        TradingSignal.SignalType.SELL, since24h))
                .alertSignals24h(signalRepository.countBySignalTypeAndTriggeredAtAfter(
                        TradingSignal.SignalType.ALERT, since24h))
                .unacknowledgedTotal(signalRepository.countByAcknowledgedFalse())
                .build();
    }

    @Transactional
    public SignalResponse acknowledgeSignal(UUID id) {
        int updated = signalRepository.acknowledgeSignal(id);
        if (updated == 0) {
            throw new ResourceNotFoundException("TradingSignal", id.toString());
        }
        return signalRepository.findById(id)
                .map(mapper::toSignalResponse)
                .orElseThrow(() -> new ResourceNotFoundException("TradingSignal", id.toString()));
    }
}
