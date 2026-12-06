package com.forkan.expenses.project;

public class ExpenseProjectNotFoundException extends RuntimeException {
    public ExpenseProjectNotFoundException(Long id) {
        super("Project not found: " + id);
    }
}
