package com.energytrading.dto.response;

import lombok.Builder;
import lombok.Value;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Value @Builder
public class PriceHistoryResponse {
    UUID          id;
    String        instrument;
    BigDecimal    priceEurMwh;
    String        exchange;
    BigDecimal    volumeMwh;
    LocalDateTime recordedAt;
}
