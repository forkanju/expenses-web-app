package com.forkan.expenses.trip.dto;

import java.math.BigDecimal;

public record SettlementRecommendation(
        Long payerMemberId,
        String payerMemberName,
        String payerPictureUrl,
        Long receiverMemberId,
        String receiverMemberName,
        String receiverPictureUrl,
        BigDecimal amount
) {
}
