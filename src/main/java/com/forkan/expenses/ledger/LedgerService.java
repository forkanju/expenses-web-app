package com.forkan.expenses.ledger;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@Transactional
public class LedgerService {

    private final LedgerEntryRepository repository;
    private final LedgerPaymentRepository paymentRepository;

    public LedgerService(LedgerEntryRepository repository, LedgerPaymentRepository paymentRepository) {
        this.repository = repository;
        this.paymentRepository = paymentRepository;
    }

    @Transactional(readOnly = true)
    public List<LedgerEntryResponse> getEntries(String userId, LedgerType type, LedgerStatus status, String personName, String search) {
        Specification<LedgerEntry> spec = (root, query, cb) -> cb.equal(root.get("userId"), userId);

        if (type != null) {
            spec = spec.and((root, query, cb) -> cb.equal(root.get("type"), type));
        }

        if (status != null) {
            if (status == LedgerStatus.PENDING) {
                spec = spec.and((root, query, cb) -> root.get("status").in(
                        LedgerStatus.PENDING,
                        LedgerStatus.PARTIALLY_SETTLED
                ));
            } else {
                spec = spec.and((root, query, cb) -> cb.equal(root.get("status"), status));
            }
        }

        if (personName != null && !personName.isBlank()) {
            String cleanName = personName.trim().toLowerCase(Locale.ROOT);
            spec = spec.and((root, query, cb) -> cb.equal(cb.lower(root.get("personName")), cleanName));
        }

        if (search != null && !search.isBlank()) {
            String term = "%" + search.trim().toLowerCase(Locale.ROOT) + "%";
            spec = spec.and((root, query, cb) -> cb.or(
                    cb.like(cb.lower(root.get("personName")), term),
                    cb.like(cb.lower(cb.coalesce(root.get("note"), "")), term)
            ));
        }

        List<LedgerEntry> entries = repository.findAll(spec)
                .stream()
                .sorted(Comparator.comparing(LedgerEntry::getEntryDate).reversed()
                        .thenComparing(Comparator.comparing(LedgerEntry::getId).reversed()))
                .toList();

        if (entries.isEmpty()) {
            return Collections.emptyList();
        }

        // Fetch payments for entries
        List<Long> entryIds = entries.stream().map(LedgerEntry::getId).toList();
        Map<Long, List<LedgerPaymentResponse>> paymentsByEntryId = entryIds.stream()
                .collect(Collectors.toMap(
                        id -> id,
                        id -> paymentRepository.findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, id)
                                .stream().map(LedgerPaymentResponse::from).toList()
                ));

        return entries.stream()
                .map(entry -> LedgerEntryResponse.from(entry, paymentsByEntryId.getOrDefault(entry.getId(), List.of())))
                .toList();
    }

    @Transactional(readOnly = true)
    public LedgerEntryResponse getEntry(String userId, Long id) {
        LedgerEntry entry = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new LedgerEntryNotFoundException(id));
        List<LedgerPaymentResponse> payments = paymentRepository
                .findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, id)
                .stream()
                .map(LedgerPaymentResponse::from)
                .toList();
        return LedgerEntryResponse.from(entry, payments);
    }

    @Transactional(readOnly = true)
    public LedgerSummaryResponse getSummary(String userId) {
        List<LedgerEntry> all = repository.findAllByUserIdOrderByEntryDateDescIdDesc(userId);

        BigDecimal totalReceivable = BigDecimal.ZERO;
        BigDecimal totalPayable = BigDecimal.ZERO;
        BigDecimal totalSettled = BigDecimal.ZERO;
        long pendingCount = 0;
        long partiallySettledCount = 0;
        long settledCount = 0;

        Map<String, PersonAccumulator> personMap = new LinkedHashMap<>();

        for (LedgerEntry entry : all) {
            String personKey = entry.getPersonName().trim().toLowerCase(Locale.ROOT);
            PersonAccumulator acc = personMap.computeIfAbsent(personKey, k -> new PersonAccumulator(entry.getPersonName().trim()));

            BigDecimal remaining = entry.getRemainingAmount();
            BigDecimal settled = entry.getSettledAmount();
            totalSettled = totalSettled.add(settled);
            acc.settled = acc.settled.add(settled);

            if (entry.getStatus() == LedgerStatus.PENDING) {
                pendingCount++;
                acc.pendingCount++;
            } else if (entry.getStatus() == LedgerStatus.PARTIALLY_SETTLED) {
                partiallySettledCount++;
                acc.partiallySettledCount++;
            } else {
                settledCount++;
                acc.settledCount++;
            }

            if (entry.getStatus() != LedgerStatus.SETTLED && remaining.compareTo(BigDecimal.ZERO) > 0) {
                if (entry.getType() == LedgerType.RECEIVABLE) {
                    totalReceivable = totalReceivable.add(remaining);
                    acc.receivable = acc.receivable.add(remaining);
                } else if (entry.getType() == LedgerType.PAYABLE) {
                    totalPayable = totalPayable.add(remaining);
                    acc.payable = acc.payable.add(remaining);
                }
            }

            acc.totalCount++;
        }

        BigDecimal netBalance = totalReceivable.subtract(totalPayable);

        List<PersonSummaryResponse> persons = new ArrayList<>();
        for (PersonAccumulator acc : personMap.values()) {
            BigDecimal personNet = acc.receivable.subtract(acc.payable);
            persons.add(new PersonSummaryResponse(
                    acc.displayName,
                    acc.receivable,
                    acc.payable,
                    acc.settled,
                    personNet,
                    acc.pendingCount,
                    acc.partiallySettledCount,
                    acc.settledCount,
                    acc.totalCount
            ));
        }

        // Sort persons: those with pending/partial balance first (by absolute net balance desc), then by name
        persons.sort((a, b) -> {
            boolean aActive = (a.pendingCount() > 0 || a.partiallySettledCount() > 0);
            boolean bActive = (b.pendingCount() > 0 || b.partiallySettledCount() > 0);
            if (aActive != bActive) {
                return aActive ? -1 : 1;
            }
            int cmp = b.netBalance().abs().compareTo(a.netBalance().abs());
            if (cmp != 0) return cmp;
            return a.personName().compareToIgnoreCase(b.personName());
        });

        return new LedgerSummaryResponse(
                totalReceivable,
                totalPayable,
                totalSettled,
                netBalance,
                pendingCount,
                partiallySettledCount,
                settledCount,
                all.size(),
                persons
        );
    }

    public LedgerEntryResponse createEntry(String userId, LedgerEntryRequest request) {
        String trimmedName = request.personName().trim();
        LedgerStatus status = request.status() != null ? request.status() : LedgerStatus.PENDING;
        String note = request.note() != null && !request.note().isBlank() ? request.note().trim() : null;

        BigDecimal initialSettled = BigDecimal.ZERO;
        if (status == LedgerStatus.SETTLED) {
            initialSettled = request.amount();
        }

        LedgerEntry entry = new LedgerEntry(
                userId,
                trimmedName,
                request.type(),
                request.amount(),
                initialSettled,
                request.entryDate(),
                request.dueDate(),
                status,
                note
        );

        if (status == LedgerStatus.SETTLED) {
            entry.setSettledDate(request.settledDate() != null ? request.settledDate() : LocalDate.now());
        }

        LedgerEntry saved = repository.save(entry);

        if (status == LedgerStatus.SETTLED) {
            LocalDate payDate = request.settledDate() != null ? request.settledDate() : LocalDate.now();
            LedgerPayment payment = new LedgerPayment(saved.getId(), userId, request.amount(), payDate, "Initial full settlement");
            paymentRepository.save(payment);
        }

        List<LedgerPaymentResponse> payments = paymentRepository
                .findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, saved.getId())
                .stream().map(LedgerPaymentResponse::from).toList();

        return LedgerEntryResponse.from(saved, payments);
    }

    public LedgerEntryResponse updateEntry(String userId, Long id, LedgerEntryRequest request) {
        LedgerEntry entry = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new LedgerEntryNotFoundException(id));

        if (request.amount().compareTo(entry.getSettledAmount()) < 0) {
            throw new IllegalArgumentException("Amount (৳" + request.amount() + ") cannot be less than already settled amount (৳" + entry.getSettledAmount() + ")");
        }

        entry.setPersonName(request.personName().trim());
        entry.setType(request.type());
        entry.setAmount(request.amount());
        entry.setEntryDate(request.entryDate());
        entry.setDueDate(request.dueDate());
        String note = request.note() != null && !request.note().isBlank() ? request.note().trim() : null;
        entry.setNote(note);

        entry.recalculateStatus();

        LedgerEntry saved = repository.save(entry);
        List<LedgerPaymentResponse> payments = paymentRepository
                .findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, id)
                .stream().map(LedgerPaymentResponse::from).toList();

        return LedgerEntryResponse.from(saved, payments);
    }

    public LedgerEntryResponse updateStatus(String userId, Long id, LedgerStatus targetStatus, LocalDate settledDate) {
        LedgerEntry entry = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new LedgerEntryNotFoundException(id));

        if (targetStatus == LedgerStatus.SETTLED) {
            BigDecimal remaining = entry.getRemainingAmount();
            if (remaining.compareTo(BigDecimal.ZERO) > 0) {
                LocalDate date = settledDate != null ? settledDate : LocalDate.now();
                LedgerPayment payment = new LedgerPayment(entry.getId(), userId, remaining, date, "Full settlement payment");
                paymentRepository.save(payment);
            }
            entry.setSettledAmount(entry.getAmount());
            entry.setStatus(LedgerStatus.SETTLED);
            entry.setSettledDate(settledDate != null ? settledDate : LocalDate.now());
        } else if (targetStatus == LedgerStatus.PENDING) {
            List<LedgerPayment> settlementPayments = paymentRepository
                    .findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, id)
                    .stream()
                    .filter(p -> p.getPaymentType() == null || p.getPaymentType() == LedgerPaymentType.SETTLEMENT)
                    .toList();
            paymentRepository.deleteAll(settlementPayments);
            entry.setSettledAmount(BigDecimal.ZERO);
            entry.setStatus(LedgerStatus.PENDING);
            entry.setSettledDate(null);
        }

        LedgerEntry saved = repository.save(entry);
        List<LedgerPaymentResponse> payments = paymentRepository
                .findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, id)
                .stream().map(LedgerPaymentResponse::from).toList();

        return LedgerEntryResponse.from(saved, payments);
    }

    /**
     * Record a partial or full settlement payment or add more amount towards a ledger entry.
     */
    public LedgerEntryResponse recordPayment(String userId, Long entryId, LedgerPaymentRequest request) {
        LedgerEntry entry = repository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new LedgerEntryNotFoundException(entryId));

        LedgerPaymentType type = request.getEffectivePaymentType();
        String note = request.note() != null && !request.note().isBlank() ? request.note().trim() : null;

        if (type == LedgerPaymentType.ADD_AMOUNT) {
            entry.setAmount(entry.getAmount().add(request.amount()));
            entry.recalculateStatus();
            if (entry.getStatus() != LedgerStatus.SETTLED) {
                entry.setSettledDate(null);
            }

            LedgerPayment payment = new LedgerPayment(entryId, userId, request.amount(), request.paymentDate(), note, LedgerPaymentType.ADD_AMOUNT);
            paymentRepository.save(payment);
        } else {
            BigDecimal remaining = entry.getRemainingAmount();
            if (remaining.compareTo(BigDecimal.ZERO) <= 0) {
                throw new IllegalArgumentException("This ledger entry is already fully settled.");
            }

            if (request.amount().compareTo(remaining) > 0) {
                throw new IllegalArgumentException("Payment amount (৳" + request.amount() + ") exceeds remaining due balance (৳" + remaining + ").");
            }

            LedgerPayment payment = new LedgerPayment(entryId, userId, request.amount(), request.paymentDate(), note, LedgerPaymentType.SETTLEMENT);
            paymentRepository.save(payment);

            entry.setSettledAmount(entry.getSettledAmount().add(request.amount()));
            entry.recalculateStatus();

            if (entry.getStatus() == LedgerStatus.SETTLED) {
                entry.setSettledDate(request.paymentDate());
            }
        }

        LedgerEntry saved = repository.save(entry);
        List<LedgerPaymentResponse> payments = paymentRepository
                .findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, entryId)
                .stream().map(LedgerPaymentResponse::from).toList();

        return LedgerEntryResponse.from(saved, payments);
    }

    /**
     * Delete an existing settlement payment or added amount and revert the entry's settled amount, total and status.
     */
    public LedgerEntryResponse deletePayment(String userId, Long entryId, Long paymentId) {
        LedgerEntry entry = repository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new LedgerEntryNotFoundException(entryId));

        LedgerPayment payment = paymentRepository.findByIdAndUserId(paymentId, userId)
                .orElseThrow(() -> new IllegalArgumentException("Payment record with id " + paymentId + " not found."));

        if (!payment.getLedgerEntryId().equals(entryId)) {
            throw new IllegalArgumentException("Payment does not belong to the specified ledger entry.");
        }

        if (payment.getPaymentType() == LedgerPaymentType.ADD_AMOUNT) {
            BigDecimal newAmount = entry.getAmount().subtract(payment.getAmount());
            if (newAmount.compareTo(entry.getSettledAmount()) < 0) {
                throw new IllegalArgumentException("Cannot delete this additional amount because settled amount (৳" + entry.getSettledAmount() + ") would exceed the new total amount (৳" + newAmount + "). Delete settlement payments first.");
            }
            entry.setAmount(newAmount);
        }

        paymentRepository.delete(payment);

        // Recalculate settled amount from remaining SETTLEMENT payments
        List<LedgerPayment> remainingPayments = paymentRepository.findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, entryId);
        BigDecimal newSettled = remainingPayments.stream()
                .filter(p -> p.getPaymentType() == null || p.getPaymentType() == LedgerPaymentType.SETTLEMENT)
                .map(LedgerPayment::getAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        entry.setSettledAmount(newSettled);
        entry.recalculateStatus();
        if (entry.getStatus() != LedgerStatus.SETTLED) {
            entry.setSettledDate(null);
        }

        LedgerEntry saved = repository.save(entry);
        List<LedgerPaymentResponse> paymentResponses = remainingPayments.stream()
                .map(LedgerPaymentResponse::from).toList();

        return LedgerEntryResponse.from(saved, paymentResponses);
    }

    @Transactional(readOnly = true)
    public List<LedgerPaymentResponse> getPayments(String userId, Long entryId) {
        // Verify entry belongs to user
        repository.findByIdAndUserId(entryId, userId)
                .orElseThrow(() -> new LedgerEntryNotFoundException(entryId));

        return paymentRepository.findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc(userId, entryId)
                .stream()
                .map(LedgerPaymentResponse::from)
                .toList();
    }

    public void deleteEntry(String userId, Long id) {
        LedgerEntry entry = repository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new LedgerEntryNotFoundException(id));
        paymentRepository.deleteAllByLedgerEntryId(id);
        repository.delete(entry);
    }

    private static class PersonAccumulator {
        final String displayName;
        BigDecimal receivable = BigDecimal.ZERO;
        BigDecimal payable = BigDecimal.ZERO;
        BigDecimal settled = BigDecimal.ZERO;
        long pendingCount = 0;
        long partiallySettledCount = 0;
        long settledCount = 0;
        long totalCount = 0;

        PersonAccumulator(String displayName) {
            this.displayName = displayName;
        }
    }
}
