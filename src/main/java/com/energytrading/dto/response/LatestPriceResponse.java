package com.energytrading.dto.response;

import com.energytrading.entity.TradingSignal;
import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Value @Builder
public class LatestPriceResponse {
    String        instrument;
    BigDecimal    priceEurMwh;
    String        exchange;
    BigDecimal    volumeMwh;
    LocalDateTime recordedAt;
}
