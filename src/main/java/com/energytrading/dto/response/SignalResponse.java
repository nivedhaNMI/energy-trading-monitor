package com.energytrading.dto.response;

import com.energytrading.entity.TradingSignal;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Value @Builder
public class SignalResponse {
    UUID                         id;
    String                       instrument;
    TradingSignal.SignalType      signalType;
    TradingSignal.Confidence      confidence;
    BigDecimal                   triggerPriceEurMwh;
    BigDecimal                   thresholdEurMwh;
    String                       rationale;
    boolean                      acknowledged;
    LocalDateTime                triggeredAt;
}
