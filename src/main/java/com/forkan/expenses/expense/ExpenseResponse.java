package com.forkan.expenses.expense;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseResponse(Long id, String title, BigDecimal amount, String category,
                              LocalDate expenseDate, String note) {
    static ExpenseResponse from(Expense expense) {
        return new ExpenseResponse(expense.getId(), expense.getTitle(), expense.getAmount(),
                expense.getCategory(), expense.getExpenseDate(), expense.getNote());
    }
}
