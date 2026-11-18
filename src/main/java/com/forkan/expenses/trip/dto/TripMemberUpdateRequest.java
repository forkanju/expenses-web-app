package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.TripMemberRole;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TripMemberUpdateRequest(
        @NotBlank(message = "Display name is required")
        @Size(max = 100, message = "Display name cannot exceed 100 characters")
        String displayName,

        @DecimalMin(value = "0.00", message = "Target budget cannot be negative")
        BigDecimal targetBudget,

        TripMemberRole role
) {
}
