package com.energytrading.kafka;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Kafka message payload for an energy price tick.
 * Serialised as JSON on the wire.
 *
 * This mirrors the structure you would receive from a real market
 * data feed (EPEX SPOT, Nord Pool) or an internal price normalisation service.
 */
public record PriceTickEvent(
        String instrument,
        BigDecimal priceEurMwh,
        String exchange,
        BigDecimal volumeMwh,
        LocalDateTime recordedAt
) {}
