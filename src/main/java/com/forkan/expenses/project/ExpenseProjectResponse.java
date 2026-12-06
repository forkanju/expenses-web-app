package com.forkan.expenses.project;

import java.math.BigDecimal;

public record ExpenseProjectResponse(
        Long id,
        String name,
        String projectMonth,
        String description,
        BigDecimal budget,
        String status,
        long expenseCount,
        long categoryCount,
        BigDecimal totalAmount
) {
    public static ExpenseProjectResponse from(ExpenseProject project,
                                              long expenseCount,
                                              long categoryCount,
                                              BigDecimal totalAmount) {
        return new ExpenseProjectResponse(
                project.getId(),
                project.getName(),
                project.getProjectMonth(),
                project.getDescription(),
                project.getBudget(),
                project.getStatus() != null ? project.getStatus() : "ACTIVE",
                expenseCount,
                categoryCount,
                totalAmount != null ? totalAmount : BigDecimal.ZERO
        );
    }
}
