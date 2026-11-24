package com.forkan.expenses.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LedgerPaymentRepository extends JpaRepository<LedgerPayment, Long> {
    List<LedgerPayment> findAllByLedgerEntryIdOrderByPaymentDateDescIdDesc(Long ledgerEntryId);
    List<LedgerPayment> findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(String userId, Long ledgerEntryId);
    Optional<LedgerPayment> findByIdAndUserId(Long id, String userId);
    void deleteAllByLedgerEntryId(Long ledgerEntryId);
}
