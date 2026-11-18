package com.forkan.expenses.trip.dto;

import java.time.LocalDateTime;

public record TripCategoryResponse(
        Long id,
        Long tripId,
        String name,
        LocalDateTime createdAt
) {
}
