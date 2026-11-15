package com.forkan.expenses.expense;

public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(Long id) {
        super("Expense with id " + id + " was not found");
    }
}
