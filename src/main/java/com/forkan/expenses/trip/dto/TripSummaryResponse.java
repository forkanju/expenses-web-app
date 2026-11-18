package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.TripStatus;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TripSummaryResponse(
        Long tripId,
        String name,
        String description,
        String destination,
        LocalDate startDate,
        LocalDate endDate,
        String currencyCode,
        TripStatus status,
        long memberCount,
        BigDecimal totalExpenseAmount,
        long totalExpenseCount,
        BigDecimal totalSettlementPayments,
        List<TripMemberResponse> members,
        List<CategoryBreakdownItem> categoryBreakdown,
        List<MemberSpendingItem> memberSpending,
        List<DailySpendingItem> spendingTimeline,
        List<TripExpenseResponse> recentExpenses,
        TripSettlementSummaryResponse settlementSummary
) {
}
