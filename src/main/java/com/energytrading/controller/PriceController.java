package com.energytrading.controller;

import com.energytrading.dto.response.LatestPriceResponse;
import com.energytrading.dto.response.PagedResponse;
import com.energytrading.dto.response.PriceHistoryResponse;
import com.energytrading.service.PriceQueryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/prices")
@RequiredArgsConstructor
@Tag(name = "Prices", description = "Energy price data — latest prices and historical series")
public class PriceController {

    private final PriceQueryService priceQueryService;

    @GetMapping
    @Operation(summary = "Get latest price for all instruments")
    public ResponseEntity<List<LatestPriceResponse>> getAllLatestPrices() {
        return ResponseEntity.ok(priceQueryService.getAllLatestPrices());
    }

    @GetMapping("/{instrument}/latest")
    @Operation(summary = "Get latest price for a specific instrument")
    public ResponseEntity<LatestPriceResponse> getLatestPrice(@PathVariable String instrument) {
        return ResponseEntity.ok(priceQueryService.getLatestPrice(instrument));
    }

    @GetMapping("/{instrument}/history")
    @Operation(summary = "Get price history for an instrument (paginated, most recent first)")
    public ResponseEntity<PagedResponse<PriceHistoryResponse>> getPriceHistory(
            @PathVariable String instrument,
            @RequestParam(defaultValue = "0")   int page,
            @RequestParam(defaultValue = "100") int size) {

        return ResponseEntity.ok(priceQueryService.getPriceHistory(instrument, page, size));
    }

    @GetMapping("/instruments")
    @Operation(summary = "List all available trading instruments")
    public ResponseEntity<List<String>> getInstruments() {
        return ResponseEntity.ok(priceQueryService.getAllInstruments());
    }
}
