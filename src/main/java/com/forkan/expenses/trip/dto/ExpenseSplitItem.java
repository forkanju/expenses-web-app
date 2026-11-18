package com.forkan.expenses.trip.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;

public record ExpenseSplitItem(
        @NotNull(message = "Member ID is required")
        Long memberId,

        @DecimalMin(value = "0.00", message = "Share amount cannot be negative")
        BigDecimal shareAmount
) {
}
