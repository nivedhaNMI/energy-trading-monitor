package com.energytrading.mapper;

import com.energytrading.dto.response.LatestPriceResponse;
import com.energytrading.dto.response.PriceHistoryResponse;
import com.energytrading.dto.response.SignalResponse;
import com.energytrading.entity.EnergyPrice;
import com.energytrading.entity.TradingSignal;
import org.mapstruct.Mapper;
import org.mapstruct.ReportingPolicy;

@Mapper(componentModel = "spring", unmappedTargetPolicy = ReportingPolicy.IGNORE)
public interface EnergyTradingMapper {

    LatestPriceResponse  toLatestPriceResponse(EnergyPrice price);
    PriceHistoryResponse toPriceHistoryResponse(EnergyPrice price);
    SignalResponse       toSignalResponse(TradingSignal signal);
}
