package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.InvitationStatus;

import java.time.LocalDateTime;

public record TripInvitationResponse(
        Long id,
        Long tripId,
        String tripName,
        Long tripMemberId,
        String invitedEmail,
        String token,
        InvitationStatus status,
        LocalDateTime expiresAt,
        String inviteUrl,
        LocalDateTime createdAt
) {
}
