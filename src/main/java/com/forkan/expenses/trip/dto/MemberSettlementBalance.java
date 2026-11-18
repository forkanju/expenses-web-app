package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.TripMemberRole;

import java.math.BigDecimal;

public record MemberSettlementBalance(
        Long memberId,
        String memberName,
        String pictureUrl,
        TripMemberRole role,
        BigDecimal targetBudget,
        BigDecimal totalPaid,
        BigDecimal totalShare,
        BigDecimal originalNetBalance,
        BigDecimal paymentsMade,
        BigDecimal paymentsReceived,
        BigDecimal currentNetBalance,
        String settlementStatus
) {
}
