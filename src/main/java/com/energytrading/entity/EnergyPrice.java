package com.energytrading.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * Represents a single energy price tick from the market.
 * Modelled after real electricity spot market data:
 * instrument (e.g. DE_BASELOAD_H1), price in EUR/MWh, source exchange.
 */
@Entity
@Table(name = "energy_prices", indexes = {
        @Index(name = "idx_prices_instrument",  columnList = "instrument"),
        @Index(name = "idx_prices_recorded_at", columnList = "recorded_at"),
        @Index(name = "idx_prices_instrument_recorded", columnList = "instrument, recorded_at")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EnergyPrice {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    /**
     * Trading instrument identifier.
     * Examples: DE_BASELOAD_H1, DE_PEAKLOAD_H1, NL_BASELOAD_H1
     * Follows EPEX SPOT naming conventions.
     */
    @Column(nullable = false, length = 50)
    private String instrument;

    /**
     * Price in EUR/MWh — the standard unit in European energy markets.
     */
    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal priceEurMwh;

    /**
     * Source exchange (e.g. EPEX_SPOT, NORDPOOL, EEX).
     */
    @Column(nullable = false, length = 30)
    private String exchange;

    /**
     * Volume traded in MWh at this price level.
     */
    @Column(precision = 12, scale = 2)
    private BigDecimal volumeMwh;

    /**
     * When this price tick was recorded (market timestamp).
     */
    @Column(nullable = false)
    private LocalDateTime recordedAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;
}
