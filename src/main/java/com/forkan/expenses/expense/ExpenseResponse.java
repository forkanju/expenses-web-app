package com.forkan.expenses.expense;

import com.forkan.expenses.project.ExpenseProject;

import java.math.BigDecimal;
import java.time.LocalDate;

public record ExpenseResponse(
        Long id,
        String title,
        BigDecimal amount,
        String category,
        LocalDate expenseDate,
        String note,
        Long projectId,
        String projectName,
        String projectMonth
) {
    static ExpenseResponse from(Expense expense) {
        ExpenseProject project = expense.getProject();
        return new ExpenseResponse(
                expense.getId(),
                expense.getTitle(),
                expense.getAmount(),
                expense.getCategory(),
                expense.getExpenseDate(),
                expense.getNote(),
                project != null ? project.getId() : null,
                project != null ? project.getName() : null,
                project != null ? project.getProjectMonth() : null
        );
    }
}
