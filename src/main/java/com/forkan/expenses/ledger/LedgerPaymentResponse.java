package com.forkan.expenses.ledger;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

public record LedgerPaymentResponse(
        Long id,
        Long ledgerEntryId,
        BigDecimal amount,
        LocalDate paymentDate,
        String note,
        LedgerPaymentType paymentType,
        LocalDateTime createdAt
) {
    public static LedgerPaymentResponse from(LedgerPayment payment) {
        return new LedgerPaymentResponse(
                payment.getId(),
                payment.getLedgerEntryId(),
                payment.getAmount(),
                payment.getPaymentDate(),
                payment.getNote(),
                payment.getPaymentType() != null ? payment.getPaymentType() : LedgerPaymentType.SETTLEMENT,
                payment.getCreatedAt()
        );
    }
}
