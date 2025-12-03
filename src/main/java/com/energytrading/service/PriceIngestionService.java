package com.energytrading.service;

import com.energytrading.config.CacheConfig;
import com.energytrading.entity.EnergyPrice;
import com.energytrading.entity.TradingSignal;
import com.energytrading.kafka.PriceTickEvent;
import com.energytrading.repository.EnergyPriceRepository;
import com.energytrading.repository.TradingSignalRepository;
import io.micrometer.core.instrument.Counter;
import io.micrometer.core.instrument.MeterRegistry;
import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Core ingestion and signal detection service.
 *
 * Pipeline per incoming price tick:
 *   1. Persist the raw price to PostgreSQL
 *   2. Evict Redis cache for this instrument (stale price removed)
 *   3. Calculate the 1-hour moving average for the instrument
 *   4. Apply signal detection rules:
 *        BUY   — current price is ≥12% below the moving average
 *        SELL  — current price is ≥12% above the moving average
 *        ALERT — price moved ≥20% in any direction (extreme volatility)
 *   5. If a signal is detected, persist it and emit a metric
 *
 * Threshold values are intentionally conservative — in a real system
 * they would be configurable per instrument and strategy.
 */
@Service
@RequiredArgsConstructor
@Slf4j
public class PriceIngestionService {

    private final EnergyPriceRepository   priceRepository;
    private final TradingSignalRepository signalRepository;
    private final MeterRegistry           meterRegistry;

    // Micrometer counters — scraped by Prometheus
    private Counter pricesIngestedCounter;
    private Counter signalsGeneratedCounter;

    private static final double BUY_THRESHOLD_PCT   =  0.88;  // price < 88% of avg → BUY
    private static final double SELL_THRESHOLD_PCT  =  1.12;  // price > 112% of avg → SELL
    private static final double ALERT_THRESHOLD_PCT =  1.20;  // price > 120% or < 80% of avg → ALERT

    @PostConstruct
    void initMetrics() {
        pricesIngestedCounter = Counter.builder("energy.prices.ingested")
                .description("Total energy price ticks ingested")
                .register(meterRegistry);

        signalsGeneratedCounter = Counter.builder("energy.signals.generated")
                .description("Total trading signals generated")
                .register(meterRegistry);
    }

    @Transactional
    @CacheEvict(value = CacheConfig.LATEST_PRICES_CACHE, key = "#event.instrument()")
    public void ingest(PriceTickEvent event) {
        // 1. Persist raw price tick
        EnergyPrice price = EnergyPrice.builder()
                .instrument(event.instrument())
                .priceEurMwh(event.priceEurMwh())
                .exchange(event.exchange())
                .volumeMwh(event.volumeMwh())
                .recordedAt(event.recordedAt())
                .build();

        priceRepository.save(price);
        pricesIngestedCounter.increment();

        // 2. Calculate 1-hour moving average
        LocalDateTime oneHourAgo = event.recordedAt().minusHours(1);
        Optional<Double> avgOpt  = priceRepository.findAveragePriceSince(event.instrument(), oneHourAgo);

        if (avgOpt.isEmpty()) {
            log.debug("Not enough history for signal detection on {}", event.instrument());
            return;
        }

        double avg          = avgOpt.get();
        double currentPrice = event.priceEurMwh().doubleValue();
        double ratio        = currentPrice / avg;

        detectAndPersistSignal(event, currentPrice, avg, ratio);
    }

    private void detectAndPersistSignal(PriceTickEvent event, double price, double avg, double ratio) {
        TradingSignal.SignalType type       = null;
        TradingSignal.Confidence confidence = TradingSignal.Confidence.MEDIUM;
        String rationale = "";
        double deviationPct = Math.abs(ratio - 1.0) * 100;

        if (ratio <= (1.0 - (1.0 - BUY_THRESHOLD_PCT))) {
            // Price is significantly below average — buying opportunity
            type       = TradingSignal.SignalType.BUY;
            rationale  = String.format(
                    "Price %.2f EUR/MWh is %.1f%% below the 1h moving average of %.2f EUR/MWh. " +
                    "Potential buying opportunity.",
                    price, deviationPct, avg
            );
            confidence = ratio < 0.80 ? TradingSignal.Confidence.HIGH : TradingSignal.Confidence.MEDIUM;

        } else if (ratio >= SELL_THRESHOLD_PCT) {
            // Price is significantly above average — selling opportunity
            type       = TradingSignal.SignalType.SELL;
            rationale  = String.format(
                    "Price %.2f EUR/MWh is %.1f%% above the 1h moving average of %.2f EUR/MWh. " +
                    "Potential selling opportunity.",
                    price, deviationPct, avg
            );
            confidence = ratio > ALERT_THRESHOLD_PCT ? TradingSignal.Confidence.HIGH : TradingSignal.Confidence.MEDIUM;

        } else if (ratio >= ALERT_THRESHOLD_PCT || ratio <= (1.0 - (ALERT_THRESHOLD_PCT - 1.0))) {
            // Extreme volatility in either direction
            type       = TradingSignal.SignalType.ALERT;
            rationale  = String.format(
                    "Extreme price movement detected: %.2f EUR/MWh deviates %.1f%% from " +
                    "1h average of %.2f EUR/MWh. Review market conditions immediately.",
                    price, deviationPct, avg
            );
            confidence = TradingSignal.Confidence.HIGH;
        }

        if (type != null) {
            BigDecimal threshold = BigDecimal.valueOf(avg * (type == TradingSignal.SignalType.BUY
                    ? BUY_THRESHOLD_PCT : SELL_THRESHOLD_PCT))
                    .setScale(4, RoundingMode.HALF_UP);

            TradingSignal signal = TradingSignal.builder()
                    .instrument(event.instrument())
                    .signalType(type)
                    .confidence(confidence)
                    .triggerPriceEurMwh(event.priceEurMwh())
                    .thresholdEurMwh(threshold)
                    .rationale(rationale)
                    .triggeredAt(event.recordedAt())
                    .build();

            signalRepository.save(signal);
            signalsGeneratedCounter.increment();

            log.info("Signal generated: type={} instrument={} price={} avg={} confidence={}",
                    type, event.instrument(), price, avg, confidence);
        }
    }
}
