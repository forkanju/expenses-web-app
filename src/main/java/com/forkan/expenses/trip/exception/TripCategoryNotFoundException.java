package com.forkan.expenses.trip.exception;

public class TripCategoryNotFoundException extends RuntimeException {
    public TripCategoryNotFoundException(String message) {
        super(message);
    }
}
