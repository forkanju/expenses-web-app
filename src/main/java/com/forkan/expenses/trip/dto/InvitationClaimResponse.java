package com.forkan.expenses.trip.dto;

public record InvitationClaimResponse(
        boolean success,
        Long tripId,
        String tripName,
        Long memberId,
        String message
) {
}
