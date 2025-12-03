package com.energytrading.entity;

import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

/**
 * A trading signal generated when a price movement meets detection criteria.
 *
 * Signal types:
 *   BUY  — price dropped below the lower threshold (opportunity to buy cheap energy)
 *   SELL — price spiked above the upper threshold (opportunity to sell at premium)
 *   ALERT — unusual volatility detected regardless of direction
 *
 * In a real system these would feed into an order management system (OMS).
 * Here they are persisted and exposed via REST for dashboard consumption.
 */
@Entity
@Table(name = "trading_signals", indexes = {
        @Index(name = "idx_signals_instrument",  columnList = "instrument"),
        @Index(name = "idx_signals_type",        columnList = "signal_type"),
        @Index(name = "idx_signals_triggered_at", columnList = "triggered_at"),
        @Index(name = "idx_signals_acknowledged", columnList = "acknowledged")
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class TradingSignal {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 50)
    private String instrument;

    @Enumerated(EnumType.STRING)
    @Column(name = "signal_type", nullable = false, length = 20)
    private SignalType signalType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    @Builder.Default
    private Confidence confidence = Confidence.MEDIUM;

    /**
     * The price that triggered this signal (EUR/MWh).
     */
    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal triggerPriceEurMwh;

    /**
     * The threshold that was crossed to generate this signal.
     */
    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal thresholdEurMwh;

    /**
     * Human-readable explanation of why this signal was generated.
     * Example: "Price 45.20 EUR/MWh dropped 12.3% below 7-day moving average"
     */
    @Column(columnDefinition = "TEXT")
    private String rationale;

    /**
     * Whether a trader has acknowledged / acted on this signal.
     */
    @Column(nullable = false)
    @Builder.Default
    private boolean acknowledged = false;

    @Column(nullable = false)
    private LocalDateTime triggeredAt;

    @CreationTimestamp
    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt;

    public enum SignalType {
        BUY, SELL, ALERT
    }

    public enum Confidence {
        LOW, MEDIUM, HIGH
    }
}
