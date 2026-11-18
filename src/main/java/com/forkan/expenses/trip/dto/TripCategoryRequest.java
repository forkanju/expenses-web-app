package com.forkan.expenses.trip.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record TripCategoryRequest(
        @NotBlank(message = "Category name is required")
        @Size(max = 50, message = "Category name cannot exceed 50 characters")
        String name
) {
}
