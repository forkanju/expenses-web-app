package com.forkan.expenses.trip.controller;

import com.forkan.expenses.trip.dto.TripCategoryRequest;
import com.forkan.expenses.trip.dto.TripCategoryResponse;
import com.forkan.expenses.trip.service.TripCategoryService;
import com.forkan.expenses.trip.service.TripSecurityService;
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
@RequestMapping("/api/trips/{tripId}/categories")
public class TripCategoryController {

    private final TripCategoryService categoryService;
    private final TripSecurityService securityService;

    public TripCategoryController(TripCategoryService categoryService, TripSecurityService securityService) {
        this.categoryService = categoryService;
        this.securityService = securityService;
    }

    @GetMapping
    public ResponseEntity<List<TripCategoryResponse>> getCategories(@PathVariable Long tripId) {
        User user = securityService.getCurrentDbUser();
        return ResponseEntity.ok(categoryService.getCategories(tripId, user.getId()));
    }

    @PostMapping
    public ResponseEntity<TripCategoryResponse> addCategory(@PathVariable Long tripId,
                                                            @Valid @RequestBody TripCategoryRequest request) {
        User user = securityService.getCurrentDbUser();
        TripCategoryResponse response = categoryService.addCategory(tripId, request, user.getId());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
