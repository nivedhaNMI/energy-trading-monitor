package com.energytrading;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Energy Trading Signal Monitor
 *
 * Ingests real-time electricity price events via Kafka,
 * detects buy/sell trading signals, caches hot data in Redis,
 * persists history in PostgreSQL, and exposes a REST API
 * for dashboards and downstream consumers.
 */
@SpringBootApplication
@EnableCaching
@EnableScheduling
public class EnergyTradingApplication {

    public static void main(String[] args) {
        SpringApplication.run(EnergyTradingApplication.class, args);
    }
}
