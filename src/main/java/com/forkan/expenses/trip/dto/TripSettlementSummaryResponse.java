package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.SettlementStatus;

import java.math.BigDecimal;
import java.util.List;

public record TripSettlementSummaryResponse(
        Long tripId,
        SettlementStatus status,
        String currencyCode,
        BigDecimal totalExpenses,
        BigDecimal totalSettlementPayments,
        List<MemberSettlementBalance> balances,
        List<SettlementRecommendation> recommendedSettlements,
        List<TripSettlementPaymentResponse> paymentsHistory
) {
}
