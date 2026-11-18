package com.forkan.expenses.trip.controller;

import com.forkan.expenses.trip.dto.TripSummaryResponse;
import com.forkan.expenses.trip.service.TripSecurityService;
import com.forkan.expenses.trip.service.TripSummaryService;
import com.forkan.expenses.user.User;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/trips/{tripId}/summary")
public class TripSummaryController {

    private final TripSummaryService summaryService;
    private final TripSecurityService securityService;

    public TripSummaryController(TripSummaryService summaryService, TripSecurityService securityService) {
        this.summaryService = summaryService;
        this.securityService = securityService;
    }

    @GetMapping
    public ResponseEntity<TripSummaryResponse> getTripSummary(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(summaryService.getTripSummary(tripId, user.getId()));
    }
}
