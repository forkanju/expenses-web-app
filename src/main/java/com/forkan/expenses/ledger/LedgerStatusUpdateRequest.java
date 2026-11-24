package com.forkan.expenses.ledger;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record LedgerStatusUpdateRequest(
        @NotNull(message = "Status is required (PENDING or SETTLED)")
        LedgerStatus status,
        LocalDate settledDate
) {}
