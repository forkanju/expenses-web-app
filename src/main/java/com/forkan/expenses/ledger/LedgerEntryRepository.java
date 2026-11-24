package com.forkan.expenses.ledger;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LedgerEntryRepository extends JpaRepository<LedgerEntry, Long>, JpaSpecificationExecutor<LedgerEntry> {
    List<LedgerEntry> findAllByUserIdOrderByEntryDateDescIdDesc(String userId);
    List<LedgerEntry> findAllByUserIdAndStatusOrderByEntryDateDescIdDesc(String userId, LedgerStatus status);
    Optional<LedgerEntry> findByIdAndUserId(Long id, String userId);
}
