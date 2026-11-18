package com.forkan.expenses.trip.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record TripSettlementPaymentRequest(
        @NotNull(message = "Payer member is required")
        Long payerMemberId,

        @NotNull(message = "Receiver member is required")
        Long receiverMemberId,

        @NotNull(message = "Amount is required")
        @DecimalMin(value = "0.01", message = "Amount must be at least 0.01")
        BigDecimal amount,

        @NotNull(message = "Payment date is required")
        LocalDate paymentDate,

        @Size(max = 500, message = "Note cannot exceed 500 characters")
        String note
) {
}
