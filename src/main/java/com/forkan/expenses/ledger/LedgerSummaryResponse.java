package com.forkan.expenses.ledger;

import java.math.BigDecimal;
import java.util.List;

public record LedgerSummaryResponse(
        BigDecimal totalReceivable,  // Total remaining receivable (You'll Get / Kar kache koto pabo)
        BigDecimal totalPayable,     // Total remaining payable (You'll Give / Ke koto pabe)
        BigDecimal totalSettled,     // Total amount settled / repaid
        BigDecimal netBalance,       // totalReceivable - totalPayable
        long pendingCount,
        long partiallySettledCount,
        long settledCount,
        long totalCount,
        List<PersonSummaryResponse> persons
) {}
