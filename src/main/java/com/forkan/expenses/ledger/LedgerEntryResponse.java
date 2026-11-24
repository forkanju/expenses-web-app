package com.forkan.expenses.ledger;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record LedgerEntryResponse(
        Long id,
        String personName,
        LedgerType type,
        BigDecimal amount,
        BigDecimal settledAmount,
        BigDecimal remainingAmount,
        LocalDate entryDate,
        LocalDate dueDate,
        LedgerStatus status,
        String note,
        LocalDate settledDate,
        LocalDateTime createdAt,
        LocalDateTime updatedAt,
        List<LedgerPaymentResponse> payments
) {
    public static LedgerEntryResponse from(LedgerEntry entry) {
        return from(entry, List.of());
    }

    public static LedgerEntryResponse from(LedgerEntry entry, List<LedgerPaymentResponse> payments) {
        BigDecimal settled = entry.getSettledAmount() != null ? entry.getSettledAmount() : BigDecimal.ZERO;
        BigDecimal remaining = entry.getAmount() != null ? entry.getAmount().subtract(settled).max(BigDecimal.ZERO) : BigDecimal.ZERO;
        return new LedgerEntryResponse(
                entry.getId(),
                entry.getPersonName(),
                entry.getType(),
                entry.getAmount(),
                settled,
                remaining,
                entry.getEntryDate(),
                entry.getDueDate(),
                entry.getStatus(),
                entry.getNote(),
                entry.getSettledDate(),
                entry.getCreatedAt(),
                entry.getUpdatedAt(),
                payments != null ? payments : List.of()
        );
    }
}
