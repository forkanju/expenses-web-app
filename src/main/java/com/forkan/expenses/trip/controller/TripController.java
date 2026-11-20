package com.forkan.expenses.trip.controller;

import com.forkan.expenses.trip.dto.TripCreateRequest;
import com.forkan.expenses.trip.dto.TripResponse;
import com.forkan.expenses.trip.dto.TripUpdateRequest;
import com.forkan.expenses.trip.service.TripSecurityService;
import com.forkan.expenses.trip.service.TripService;
import com.forkan.expenses.user.User;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/trips")
public class TripController {

    private final TripService tripService;
    private final TripSecurityService securityService;

    public TripController(TripService tripService, TripSecurityService securityService) {
        this.tripService = tripService;
        this.securityService = securityService;
    }

    @PostMapping
    public ResponseEntity<TripResponse> createTrip(@Valid @RequestBody TripCreateRequest request) {
        User user = securityService.getCurrentDbUser();
        TripResponse response = tripService.createTrip(request, user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public ResponseEntity<List<TripResponse>> getAccessibleTrips() {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(tripService.getAccessibleTrips(user.getId()));
    }

    @GetMapping("/{tripId}")
    public ResponseEntity<TripResponse> getTrip(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(tripService.getTrip(tripId, user.getId()));
    }

    @PutMapping("/{tripId}")
    public ResponseEntity<TripResponse> updateTrip(@PathVariable Long tripId,
                                                   @Valid @RequestBody TripUpdateRequest request) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(tripService.updateTrip(tripId, request, user.getId()));
    }

    @DeleteMapping("/{tripId}")
    public ResponseEntity<Void> deleteTrip(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        tripService.deleteTrip(tripId, user.getId());
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{tripId}/cancel")
    public ResponseEntity<TripResponse> cancelTrip(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(tripService.cancelOrArchiveTrip(tripId, user.getId()));
    }

    @PostMapping("/{tripId}/complete")
    public ResponseEntity<TripResponse> completeTrip(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(tripService.markCompleted(tripId, user.getId()));
    }

    @PostMapping("/{tripId}/reopen")
    public ResponseEntity<TripResponse> reopenTrip(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(tripService.reopenTrip(tripId, user.getId()));
    }
}
