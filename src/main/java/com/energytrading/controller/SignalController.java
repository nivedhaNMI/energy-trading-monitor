package com.energytrading.controller;

import com.energytrading.dto.response.PagedResponse;
import com.energytrading.dto.response.SignalResponse;
import com.energytrading.dto.response.SignalSummaryResponse;
import com.energytrading.service.SignalService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/signals")
@RequiredArgsConstructor
@Tag(name = "Signals", description = "Trading signals — buy/sell/alert events detected from market data")
public class SignalController {

    private final SignalService signalService;

    @GetMapping
    @Operation(summary = "List all signals (paginated, most recent first)")
    public ResponseEntity<PagedResponse<SignalResponse>> getAllSignals(
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(signalService.getAllSignals(page, size));
    }

    @GetMapping("/instrument/{instrument}")
    @Operation(summary = "List signals for a specific instrument")
    public ResponseEntity<PagedResponse<SignalResponse>> getSignalsByInstrument(
            @PathVariable String instrument,
            @RequestParam(defaultValue = "0")  int page,
            @RequestParam(defaultValue = "20") int size) {

        return ResponseEntity.ok(signalService.getSignalsByInstrument(instrument, page, size));
    }

    @GetMapping("/unacknowledged")
    @Operation(summary = "List all unacknowledged signals — for alert dashboard panel")
    public ResponseEntity<List<SignalResponse>> getUnacknowledged() {
        return ResponseEntity.ok(signalService.getUnacknowledgedSignals());
    }

    @GetMapping("/summary")
    @Operation(summary = "24-hour signal summary — for dashboard header stats")
    public ResponseEntity<SignalSummaryResponse> getSummary() {
        return ResponseEntity.ok(signalService.getSummary());
    }

    @PatchMapping("/{id}/acknowledge")
    @Operation(summary = "Acknowledge a signal — marks it as reviewed by a trader")
    public ResponseEntity<SignalResponse> acknowledge(@PathVariable UUID id) {
        return ResponseEntity.ok(signalService.acknowledgeSignal(id));
    }
}
