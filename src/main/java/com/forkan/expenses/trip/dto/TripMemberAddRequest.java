package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.TripMemberRole;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record TripMemberAddRequest(
        @NotBlank(message = "Display name is required")
        @Size(max = 100, message = "Display name cannot exceed 100 characters")
        String displayName,

        @Email(message = "Invalid email format")
        @Size(max = 255, message = "Email cannot exceed 255 characters")
        String invitedEmail,

        @DecimalMin(value = "0.00", message = "Target budget cannot be negative")
        BigDecimal targetBudget,

        TripMemberRole role
) {
}
