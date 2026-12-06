package com.forkan.expenses.project;

public class ExpenseProjectInUseException extends RuntimeException {
    public ExpenseProjectInUseException(String message) {
        super(message);
    }
}
