package com.forkan.expenses.trip.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Size;

public record TripInvitationRequest(
        @Email(message = "Invalid email format")
        @Size(max = 255, message = "Email cannot exceed 255 characters")
        String invitedEmail,

        @Size(max = 100, message = "Display name cannot exceed 100 characters")
        String displayName
) {
}
