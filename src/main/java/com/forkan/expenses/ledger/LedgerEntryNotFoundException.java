package com.forkan.expenses.ledger;

public class LedgerEntryNotFoundException extends RuntimeException {
    public LedgerEntryNotFoundException(Long id) {
        super("Ledger entry with id " + id + " was not found");
    }
}
