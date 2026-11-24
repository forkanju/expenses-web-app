package com.forkan.expenses.ledger;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.LocalDate;

public record LedgerPaymentRequest(
        @NotNull(message = "Payment amount is required")
        @DecimalMin(value = "0.01", message = "Payment amount must be at least 0.01")
        BigDecimal amount,

        @NotNull(message = "Payment date is required")
        LocalDate paymentDate,

        @Size(max = 500, message = "Note cannot exceed 500 characters")
        String note,

        LedgerPaymentType paymentType
) {
    public LedgerPaymentRequest(BigDecimal amount, LocalDate paymentDate, String note) {
        this(amount, paymentDate, note, LedgerPaymentType.SETTLEMENT);
    }

    public LedgerPaymentType getEffectivePaymentType() {
        return paymentType != null ? paymentType : LedgerPaymentType.SETTLEMENT;
    }
}
