package com.energytrading.simulator;

import com.energytrading.kafka.PriceTickEvent;
import com.energytrading.kafka.producer.PriceTickProducer;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Simulates real-time electricity market price feeds.
 *
 * Models realistic behaviour:
 *   - Mean-reverting random walk (Ornstein-Uhlenbeck process approximation)
 *   - Instruments calibrated to real European electricity market ranges
 *   - Occasional volatility spikes (simulates grid events, demand surges)
 *   - Volume varies with price level
 *
 * In production this component would be replaced by a connector to
 * EPEX SPOT's API, Nord Pool's data feed, or a Refinitiv/Bloomberg adapter.
 *
 * Publishes to Kafka every 2 seconds per instrument.
 */
@Component
@RequiredArgsConstructor
@Slf4j
public class PriceSimulator {

    private final PriceTickProducer producer;
    private final Random random = new Random();

    /**
     * Current simulated price state per instrument.
     * Uses ConcurrentHashMap because @Scheduled runs on a separate thread.
     */
    private final Map<String, Double> currentPrices = new ConcurrentHashMap<>(Map.of(
            "DE_BASELOAD_H1",  85.0,   // Germany base load, hourly
            "DE_PEAKLOAD_H1",  102.0,  // Germany peak load, hourly
            "NL_BASELOAD_H1",  83.0,   // Netherlands base load
            "FR_BASELOAD_H1",  79.0,   // France base load
            "GB_BASELOAD_H1",  95.0    // Great Britain base load
    ));

    /**
     * Mean reversion levels (long-run average) per instrument.
     * Prices drift back toward these values over time.
     */
    private static final Map<String, Double> MEAN_LEVELS = Map.of(
            "DE_BASELOAD_H1",  82.0,
            "DE_PEAKLOAD_H1",  99.0,
            "NL_BASELOAD_H1",  80.0,
            "FR_BASELOAD_H1",  76.0,
            "GB_BASELOAD_H1",  92.0
    );

    private static final String EXCHANGE    = "EPEX_SPOT";
    private static final double REVERSION   = 0.08;    // mean-reversion speed
    private static final double VOLATILITY  = 2.5;     // base volatility EUR/MWh
    private static final double SPIKE_PROB  = 0.04;    // 4% chance of a spike per tick

    @Scheduled(fixedDelayString = "${app.simulator.interval-ms:2000}")
    public void tick() {
        currentPrices.forEach((instrument, currentPrice) -> {
            double newPrice = nextPrice(instrument, currentPrice);
            currentPrices.put(instrument, newPrice);

            BigDecimal price  = BigDecimal.valueOf(newPrice).setScale(4, RoundingMode.HALF_UP);
            BigDecimal volume = simulateVolume(newPrice);

            producer.publish(new PriceTickEvent(
                    instrument,
                    price,
                    EXCHANGE,
                    volume,
                    LocalDateTime.now()
            ));
        });
    }

    /**
     * Ornstein-Uhlenbeck mean-reverting step.
     * dX = θ(μ - X)dt + σ·dW
     * where θ = reversion speed, μ = mean level, σ = volatility, dW = Wiener increment
     */
    private double nextPrice(String instrument, double current) {
        double mean      = MEAN_LEVELS.getOrDefault(instrument, 80.0);
        double reversion = REVERSION * (mean - current);
        double noise     = VOLATILITY * random.nextGaussian();

        // Occasional spike — simulates grid events, demand surges
        double spike = (random.nextDouble() < SPIKE_PROB)
                ? (random.nextBoolean() ? 1 : -1) * (15 + random.nextDouble() * 25)
                : 0.0;

        // Floor at 5 EUR/MWh — prices rarely go below zero in normal conditions
        return Math.max(5.0, current + reversion + noise + spike);
    }

    /**
     * Volume is inversely correlated with extreme prices (realistic market behaviour).
     */
    private BigDecimal simulateVolume(double price) {
        double base   = 500 + random.nextDouble() * 500;
        double factor = price > 120 ? 0.6 : (price < 40 ? 0.7 : 1.0);
        return BigDecimal.valueOf(base * factor).setScale(2, RoundingMode.HALF_UP);
    }
}
