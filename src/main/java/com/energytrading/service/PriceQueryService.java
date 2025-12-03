package com.energytrading.service;

import com.energytrading.config.CacheConfig;
import com.energytrading.dto.response.LatestPriceResponse;
import com.energytrading.dto.response.PagedResponse;
import com.energytrading.dto.response.PriceHistoryResponse;
import com.energytrading.entity.EnergyPrice;
import com.energytrading.exception.ResourceNotFoundException;
import com.energytrading.mapper.EnergyTradingMapper;
import com.energytrading.repository.EnergyPriceRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Read-side service for energy prices.
 * Separating reads from writes (CQRS-lite pattern) makes caching explicit
 * and keeps the ingestion path free from query complexity.
 */
@Service
@RequiredArgsConstructor
@Slf4j
@Transactional(readOnly = true)
public class PriceQueryService {

    private final EnergyPriceRepository priceRepository;
    private final EnergyTradingMapper   mapper;

    /**
     * Returns the most recent price for an instrument.
     * Cached in Redis — this is the hot path hit by the dashboard every second.
     * TTL: 5 seconds (configured in CacheConfig — stale but fast).
     */
    @Cacheable(value = CacheConfig.LATEST_PRICES_CACHE, key = "#instrument")
    public LatestPriceResponse getLatestPrice(String instrument) {
        log.debug("Cache miss — fetching latest price for {}", instrument);
        return priceRepository.findTopByInstrumentOrderByRecordedAtDesc(instrument)
                .map(mapper::toLatestPriceResponse)
                .orElseThrow(() -> new ResourceNotFoundException("Instrument", instrument));
    }

    /**
     * Returns the latest price for all known instruments.
     * Powers the dashboard's market overview panel.
     */
    public List<LatestPriceResponse> getAllLatestPrices() {
        return priceRepository.findAllInstruments()
                .stream()
                .map(instrument -> priceRepository
                        .findTopByInstrumentOrderByRecordedAtDesc(instrument)
                        .map(mapper::toLatestPriceResponse)
                        .orElse(null))
                .filter(r -> r != null)
                .toList();
    }

    /**
     * Returns paginated price history for charting.
     */
    public PagedResponse<PriceHistoryResponse> getPriceHistory(String instrument, int page, int size) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("recordedAt").descending());
        Page<PriceHistoryResponse> result = priceRepository
                .findAllByInstrumentOrderByRecordedAtDesc(instrument, pageable)
                .map(mapper::toPriceHistoryResponse);
        return PagedResponse.of(result);
    }

    public List<String> getAllInstruments() {
        return priceRepository.findAllInstruments();
    }
}
