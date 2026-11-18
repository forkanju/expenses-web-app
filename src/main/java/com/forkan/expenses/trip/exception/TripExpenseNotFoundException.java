package com.forkan.expenses.trip.exception;

public class TripExpenseNotFoundException extends RuntimeException {
    public TripExpenseNotFoundException(String message) {
        super(message);
    }
}
