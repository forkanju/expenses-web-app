package com.forkan.expenses.trip.dto;

import java.math.BigDecimal;

public record TripExpenseSplitResponse(
        Long id,
        Long tripExpenseId,
        Long tripMemberId,
        String memberDisplayName,
        String memberPictureUrl,
        BigDecimal shareAmount
) {
}
