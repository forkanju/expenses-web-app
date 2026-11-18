package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;

public record TripMemberResponse(
        Long id,
        Long tripId,
        Long userId,
        String displayName,
        String invitedEmail,
        BigDecimal targetBudget,
        TripMemberRole role,
        TripMemberStatus status,
        LocalDateTime createdAt,
        LocalDateTime joinedAt,
        String pictureUrl,
        boolean isCurrentUser,
        BigDecimal totalPaid,
        BigDecimal totalShare,
        BigDecimal netBalance,
        BigDecimal budgetRemaining,
        BigDecimal budgetOverspent
) {
}
