package com.forkan.expenses.trip.exception;

public class TripMemberNotFoundException extends RuntimeException {
    public TripMemberNotFoundException(String message) {
        super(message);
    }
}
