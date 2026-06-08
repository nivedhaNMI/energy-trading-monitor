package com.energytrading.dto.response;

import lombok.Builder;
import lombok.Value;

@Value @Builder
public class SignalSummaryResponse {
    long buySignals24h;
    long sellSignals24h;
    long alertSignals24h;
    long unacknowledgedTotal;
}
