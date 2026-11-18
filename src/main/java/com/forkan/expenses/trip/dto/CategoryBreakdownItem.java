package com.forkan.expenses.trip.dto;

import java.math.BigDecimal;

public record CategoryBreakdownItem(
        Long categoryId,
        String categoryName,
        BigDecimal totalAmount,
        double percentage,
        long count
) {
}
