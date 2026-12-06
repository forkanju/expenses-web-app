package com.forkan.expenses.common;

import com.forkan.expenses.expense.ResourceNotFoundException;
import com.forkan.expenses.category.CategoryInUseException;
import com.forkan.expenses.category.CategoryNotFoundException;
import com.forkan.expenses.ledger.LedgerEntryNotFoundException;
import com.forkan.expenses.project.ExpenseProjectInUseException;
import com.forkan.expenses.project.ExpenseProjectNotFoundException;
import com.forkan.expenses.trip.exception.TripAccessDeniedException;
import com.forkan.expenses.trip.exception.TripCategoryNotFoundException;
import com.forkan.expenses.trip.exception.TripConflictException;
import com.forkan.expenses.trip.exception.TripExpenseNotFoundException;
import com.forkan.expenses.trip.exception.TripMemberNotFoundException;
import com.forkan.expenses.trip.exception.TripNotFoundException;
import com.forkan.expenses.trip.exception.TripValidationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.Map;

@RestControllerAdvice
public class ApiExceptionHandler {
    @ExceptionHandler({
            ResourceNotFoundException.class,
            CategoryNotFoundException.class,
            ExpenseProjectNotFoundException.class,
            LedgerEntryNotFoundException.class,
            TripNotFoundException.class,
            TripMemberNotFoundException.class,
            TripExpenseNotFoundException.class,
            TripCategoryNotFoundException.class
    })
    ResponseEntity<Map<String, String>> notFound(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(TripAccessDeniedException.class)
    ResponseEntity<Map<String, String>> accessDenied(TripAccessDeniedException exception) {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler({
            IllegalArgumentException.class,
            CategoryInUseException.class,
            ExpenseProjectInUseException.class,
            TripConflictException.class
    })
    ResponseEntity<Map<String, String>> conflict(RuntimeException exception) {
        return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(TripValidationException.class)
    ResponseEntity<Map<String, String>> validationException(TripValidationException exception) {
        return ResponseEntity.badRequest().body(Map.of("message", exception.getMessage()));
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<Map<String, String>> validation(MethodArgumentNotValidException exception) {
        String message = exception.getBindingResult().getFieldErrors().stream()
                .findFirst().map(error -> error.getField() + ": " + error.getDefaultMessage())
                .orElse("Invalid request");
        return ResponseEntity.badRequest().body(Map.of("message", message));
    }
}
