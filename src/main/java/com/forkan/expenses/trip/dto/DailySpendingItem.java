package com.forkan.expenses.trip.dto;

import java.math.BigDecimal;
import java.time.LocalDate;

public record DailySpendingItem(
        LocalDate date,
        BigDecimal amount,
        long count
) {
}
