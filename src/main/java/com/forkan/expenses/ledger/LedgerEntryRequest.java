package com.forkan.expenses.ledger;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LedgerEntryRequest(
        @NotBlank(message = "Person name is required")
        @Size(max = 100, message = "Person name cannot exceed 100 characters")
        String personName,

        @NotNull(message = "Type is required (RECEIVABLE or PAYABLE)")
        LedgerType type,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
        BigDecimal amount,

        @NotNull(message = "Entry date is required")
        LocalDate entryDate,

        LocalDate dueDate,

        LedgerStatus status,

        @Size(max = 500, message = "Note cannot exceed 500 characters")
        String note,

        LocalDate settledDate
) {}
