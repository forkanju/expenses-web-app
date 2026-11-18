package com.forkan.expenses.trip.dto;

import java.time.LocalDate;

public record InvitationPreviewResponse(
        String token,
        Long tripId,
        String tripName,
        String destination,
        LocalDate startDate,
        LocalDate endDate,
        String inviterName,
        String invitedEmail,
        boolean isExpired,
        boolean isAlreadyMember
) {
}
