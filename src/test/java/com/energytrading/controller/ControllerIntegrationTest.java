package com.energytrading.controller;

import com.energytrading.dto.response.LatestPriceResponse;
import com.energytrading.dto.response.SignalSummaryResponse;
import com.energytrading.exception.ResourceNotFoundException;
import com.energytrading.exception.handler.GlobalExceptionHandler;
import com.energytrading.service.PriceQueryService;
import com.energytrading.service.SignalService;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

import static org.mockito.BDDMockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultHandlers.print;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@WebMvcTest({PriceController.class, SignalController.class})
@Import(GlobalExceptionHandler.class)
@DisplayName("REST Controllers")
class ControllerIntegrationTest {

    @Autowired MockMvc mockMvc;

    @MockBean PriceQueryService priceQueryService;
    @MockBean SignalService     signalService;

    @Nested
    @DisplayName("GET /api/v1/prices")
    class GetAllPrices {

        @Test
        @DisplayName("returns 200 with list of latest prices")
        void returns200() throws Exception {
            LatestPriceResponse price = LatestPriceResponse.builder()
                    .instrument("DE_BASELOAD_H1")
                    .priceEurMwh(new BigDecimal("87.50"))
                    .exchange("EPEX_SPOT")
                    .volumeMwh(new BigDecimal("650.00"))
                    .recordedAt(LocalDateTime.now())
                    .build();

            given(priceQueryService.getAllLatestPrices()).willReturn(List.of(price));

            mockMvc.perform(get("/api/v1/prices"))
                    .andDo(print())
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$[0].instrument").value("DE_BASELOAD_H1"))
                    .andExpect(jsonPath("$[0].priceEurMwh").value(87.50));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/prices/{instrument}/latest")
    class GetLatestPrice {

        @Test
        @DisplayName("returns 200 with latest price for instrument")
        void returns200WhenFound() throws Exception {
            LatestPriceResponse price = LatestPriceResponse.builder()
                    .instrument("DE_BASELOAD_H1")
                    .priceEurMwh(new BigDecimal("87.50"))
                    .exchange("EPEX_SPOT")
                    .recordedAt(LocalDateTime.now())
                    .build();

            given(priceQueryService.getLatestPrice("DE_BASELOAD_H1")).willReturn(price);

            mockMvc.perform(get("/api/v1/prices/DE_BASELOAD_H1/latest"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.instrument").value("DE_BASELOAD_H1"))
                    .andExpect(jsonPath("$.exchange").value("EPEX_SPOT"));
        }

        @Test
        @DisplayName("returns 404 when instrument has no data")
        void returns404WhenNotFound() throws Exception {
            given(priceQueryService.getLatestPrice("UNKNOWN"))
                    .willThrow(new ResourceNotFoundException("Instrument", "UNKNOWN"));

            mockMvc.perform(get("/api/v1/prices/UNKNOWN/latest"))
                    .andExpect(status().isNotFound())
                    .andExpect(jsonPath("$.title").value("Resource Not Found"));
        }
    }

    @Nested
    @DisplayName("GET /api/v1/signals/summary")
    class GetSummary {

        @Test
        @DisplayName("returns 200 with signal counts")
        void returns200() throws Exception {
            SignalSummaryResponse summary = SignalSummaryResponse.builder()
                    .buySignals24h(5)
                    .sellSignals24h(3)
                    .alertSignals24h(1)
                    .unacknowledgedTotal(4)
                    .build();

            given(signalService.getSummary()).willReturn(summary);

            mockMvc.perform(get("/api/v1/signals/summary"))
                    .andExpect(status().isOk())
                    .andExpect(jsonPath("$.buySignals24h").value(5))
                    .andExpect(jsonPath("$.unacknowledgedTotal").value(4));
        }
    }
}
