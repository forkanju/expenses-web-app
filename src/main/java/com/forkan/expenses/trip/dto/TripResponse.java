package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record TripResponse(
        Long id,
        String name,
        String description,
        String destination,
        LocalDate startDate,
        LocalDate endDate,
        Long createdByUserId,
        String currencyCode,
        TripStatus status,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        long memberCount,
        boolean isOwner,
        TripMemberRole userRole,
        BigDecimal totalCost,
        BigDecimal paidUpfront,
        BigDecimal shareCost,
        BigDecimal netBalance
) {
}
