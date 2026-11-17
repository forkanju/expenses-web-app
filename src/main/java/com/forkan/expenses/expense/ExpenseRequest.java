package com.forkan.expenses.expense;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseRequest(
        String title,
        @NotNull(message = "Amount is required") @DecimalMin(value = "0.01", message = "Amount must be greater than zero") BigDecimal amount,
        @NotBlank(message = "Category is required") String category,
        @NotNull(message = "Expense date is required") LocalDate expenseDate,
        String note
) {
    public String effectiveTitle() {
        return (title != null && !title.isBlank()) ? title.trim() : category;
    }
}
