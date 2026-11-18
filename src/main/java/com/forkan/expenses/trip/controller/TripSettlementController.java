package com.forkan.expenses.trip.controller;

import com.forkan.expenses.trip.dto.TripSettlementPaymentRequest;
import com.forkan.expenses.trip.dto.TripSettlementPaymentResponse;
import com.forkan.expenses.trip.dto.TripSettlementSummaryResponse;
import com.forkan.expenses.trip.service.TripSecurityService;
import com.forkan.expenses.trip.service.TripSettlementService;
import com.forkan.expenses.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/settlements")
public class TripSettlementController {

    private final TripSettlementService settlementService;
    private final TripSecurityService securityService;

    public TripSettlementController(TripSettlementService settlementService, TripSecurityService securityService) {
        this.settlementService = settlementService;
        this.securityService = securityService;
    }

    @GetMapping
    public ResponseEntity<TripSettlementSummaryResponse> getSettlementSummary(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(settlementService.getSettlementSummary(tripId, user.getId()));
    }

    @PostMapping("/payments")
    public ResponseEntity<TripSettlementPaymentResponse> recordPayment(@PathVariable Long tripId,
                                                                       @Valid @RequestBody TripSettlementPaymentRequest request) {
        User user = securityService.getCurrentDbUser();
        TripSettlementPaymentResponse response = settlementService.recordPayment(tripId, request, user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/payments")
    public ResponseEntity<List<TripSettlementPaymentResponse>> getPaymentsHistory(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(settlementService.getPaymentsHistory(tripId, user.getId()));
    }
}
