package com.forkan.expenses.trip.controller;

import com.forkan.expenses.trip.dto.TripExpenseCreateRequest;
import com.forkan.expenses.trip.dto.TripExpenseResponse;
import com.forkan.expenses.trip.dto.TripExpenseUpdateRequest;
import com.forkan.expenses.trip.service.TripExpenseService;
import com.forkan.expenses.trip.service.TripSecurityService;
import com.forkan.expenses.user.User;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/trips/{tripId}/expenses")
public class TripExpenseController {

    private final TripExpenseService expenseService;
    private final TripSecurityService securityService;

    public TripExpenseController(TripExpenseService expenseService, TripSecurityService securityService) {
        this.expenseService = expenseService;
        this.securityService = securityService;
    }

    @GetMapping
    public ResponseEntity<List<TripExpenseResponse>> getExpenses(
            @PathVariable Long tripId,
            @RequestParam(required = false) Long categoryId,
            @RequestParam(required = false) Long paidByMemberId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(expenseService.getExpenses(tripId, categoryId, paidByMemberId, from, to, user.getId()));
    }

    @PostMapping
    public ResponseEntity<TripExpenseResponse> createExpense(@PathVariable Long tripId,
                                                             @Valid @RequestBody TripExpenseCreateRequest request) {
        User user = securityService.getCurrentDbUser();
        TripExpenseResponse response = expenseService.createExpense(tripId, request, user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{expenseId}")
    public ResponseEntity<TripExpenseResponse> getExpense(@PathVariable Long tripId,
                                                          @PathVariable Long expenseId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(expenseService.getExpense(tripId, expenseId, user.getId()));
    }

    @PutMapping("/{expenseId}")
    public ResponseEntity<TripExpenseResponse> updateExpense(@PathVariable Long tripId,
                                                             @PathVariable Long expenseId,
                                                             @Valid @RequestBody TripExpenseUpdateRequest request) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(expenseService.updateExpense(tripId, expenseId, request, user.getId()));
    }

    @DeleteMapping("/{expenseId}")
    public ResponseEntity<Void> deleteExpense(@PathVariable Long tripId,
                                              @PathVariable Long expenseId) {
        User user = securityService.getCurrentDbUser();
        expenseService.deleteExpense(tripId, expenseId, user.getId());
        return ResponseEntity.noContent().build();
    }
}
