package com.forkan.expenses.trip.dto;

import com.forkan.expenses.trip.enums.SplitType;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public record TripExpenseUpdateRequest(
        @NotNull(message = "Paid by member is required")
        Long paidByMemberId,

        @Size(max = 150, message = "Title cannot exceed 150 characters")
        String title,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
        BigDecimal amount,

        @NotNull(message = "Category is required")
        Long categoryId,

        @Size(max = 500, message = "Note cannot exceed 500 characters")
        String note,

        @NotNull(message = "Expense date is required")
        LocalDate expenseDate,

        @NotNull(message = "Split type is required")
        SplitType splitType,

        @NotEmpty(message = "At least one participant must be selected for sharing")
        List<Long> participantMemberIds,

        List<ExpenseSplitItem> customSplits
) {
}
