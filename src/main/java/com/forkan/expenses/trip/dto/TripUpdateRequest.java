package com.forkan.expenses.trip.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TripUpdateRequest(
        @NotBlank(message = "Trip name is required")
        @Size(max = 100, message = "Trip name cannot exceed 100 characters")
        String name,

        @Size(max = 500, message = "Description cannot exceed 500 characters")
        String description,

        @Size(max = 150, message = "Destination cannot exceed 150 characters")
        String destination,

        LocalDate startDate,
        LocalDate endDate,

        @Size(max = 10, message = "Currency code cannot exceed 10 characters")
        String currencyCode
) {
}
