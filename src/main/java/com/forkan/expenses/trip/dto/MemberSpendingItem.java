package com.forkan.expenses.trip.dto;

import java.math.BigDecimal;

public record MemberSpendingItem(
        Long memberId,
        String memberName,
        String pictureUrl,
        BigDecimal totalPaid,
        double percentage
) {
}
