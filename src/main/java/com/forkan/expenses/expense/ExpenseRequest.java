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
        String note,
        Long projectId
) {
    public ExpenseRequest(String title, BigDecimal amount, String category, LocalDate expenseDate, String note) {
        this(title, amount, category, expenseDate, note, null);
    }

    public String effectiveTitle() {
        if (title != null && !title.isBlank()) {
            return title.trim();
        }
        if (note != null && !note.isBlank()) {
            return note.trim();
        }
        return category;
    }
}
