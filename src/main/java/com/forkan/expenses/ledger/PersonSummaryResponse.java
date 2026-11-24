package com.forkan.expenses.ledger;

import java.math.BigDecimal;

public record PersonSummaryResponse(
        String personName,
        BigDecimal totalReceivable,  // Remaining due receivable from this person (kar kache koto pabo)
        BigDecimal totalPayable,     // Remaining due payable to this person (ke koto pabe)
        BigDecimal totalSettled,     // Total amount settled/repaid with this person
        BigDecimal netBalance,       // totalReceivable - totalPayable (+ means you'll get, - means you owe)
        long pendingCount,
        long partiallySettledCount,
        long settledCount,
        long totalCount
) {}
