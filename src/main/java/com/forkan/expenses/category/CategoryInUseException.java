package com.forkan.expenses.category;

public class CategoryInUseException extends RuntimeException {
    public CategoryInUseException() {
        super("Category already used in existing expenses and cannot be deleted");
    }
}
