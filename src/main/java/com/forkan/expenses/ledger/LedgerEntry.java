package com.forkan.expenses.ledger;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ledger_entries", indexes = {
        @Index(name = "idx_ledger_user_id", columnList = "user_id"),
        @Index(name = "idx_ledger_user_date", columnList = "user_id, entry_date"),
        @Index(name = "idx_ledger_user_status", columnList = "user_id, status")
})
public class LedgerEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;

    @Column(name = "person_name", length = 100, nullable = false)
    private String personName;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LedgerType type;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "settled_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal settledAmount = BigDecimal.ZERO;

    @Column(name = "entry_date", nullable = false)
    private LocalDate entryDate;

    @Column(name = "due_date")
    private LocalDate dueDate;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private LedgerStatus status = LedgerStatus.PENDING;

    @Column(length = 500)
    private String note;

    @Column(name = "settled_date")
    private LocalDate settledDate;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    public LedgerEntry() {}

    public LedgerEntry(String userId, String personName, LedgerType type, BigDecimal amount,
                       LocalDate entryDate, LocalDate dueDate, LedgerStatus status, String note) {
        this(userId, personName, type, amount, BigDecimal.ZERO, entryDate, dueDate, status, note);
    }

    public LedgerEntry(String userId, String personName, LedgerType type, BigDecimal amount, BigDecimal settledAmount,
                       LocalDate entryDate, LocalDate dueDate, LedgerStatus status, String note) {
        this.userId = userId;
        this.personName = personName;
        this.type = type;
        this.amount = amount;
        this.settledAmount = settledAmount != null ? settledAmount : BigDecimal.ZERO;
        this.entryDate = entryDate;
        this.dueDate = dueDate;
        this.status = status != null ? status : LedgerStatus.PENDING;
        this.note = note;
    }

    public BigDecimal getRemainingAmount() {
        if (amount == null) return BigDecimal.ZERO;
        BigDecimal settled = settledAmount != null ? settledAmount : BigDecimal.ZERO;
        return amount.subtract(settled).max(BigDecimal.ZERO);
    }

    public void recalculateStatus() {
        if (this.settledAmount == null) {
            this.settledAmount = BigDecimal.ZERO;
        }
        if (this.amount != null && this.settledAmount.compareTo(this.amount) >= 0) {
            this.status = LedgerStatus.SETTLED;
            if (this.settledDate == null) {
                this.settledDate = LocalDate.now();
            }
        } else if (this.settledAmount.compareTo(BigDecimal.ZERO) > 0) {
            this.status = LedgerStatus.PARTIALLY_SETTLED;
            this.settledDate = null;
        } else {
            this.status = LedgerStatus.PENDING;
            this.settledDate = null;
        }
    }

    @PrePersist
    public void onPrePersist() {
        LocalDateTime now = LocalDateTime.now();
        this.createdAt = now;
        this.updatedAt = now;
        if (this.settledAmount == null) {
            this.settledAmount = BigDecimal.ZERO;
        }
        if (this.status == null) {
            this.status = LedgerStatus.PENDING;
        }
        if (this.status == LedgerStatus.SETTLED) {
            if (this.settledDate == null) {
                this.settledDate = LocalDate.now();
            }
            if (this.settledAmount.compareTo(BigDecimal.ZERO) <= 0 && this.amount != null) {
                this.settledAmount = this.amount;
            }
        }
    }

    @PreUpdate
    public void onPreUpdate() {
        this.updatedAt = LocalDateTime.now();
        if (this.settledAmount == null) {
            this.settledAmount = BigDecimal.ZERO;
        }
        if (this.status == LedgerStatus.SETTLED) {
            if (this.settledDate == null) {
                this.settledDate = LocalDate.now();
            }
        } else if (this.status == LedgerStatus.PENDING) {
            this.settledDate = null;
        }
    }

    public Long getId() {
        return id;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getPersonName() {
        return personName;
    }

    public void setPersonName(String personName) {
        this.personName = personName;
    }

    public LedgerType getType() {
        return type;
    }

    public void setType(LedgerType type) {
        this.type = type;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public BigDecimal getSettledAmount() {
        return settledAmount != null ? settledAmount : BigDecimal.ZERO;
    }

    public void setSettledAmount(BigDecimal settledAmount) {
        this.settledAmount = settledAmount != null ? settledAmount : BigDecimal.ZERO;
    }

    public LocalDate getEntryDate() {
        return entryDate;
    }

    public void setEntryDate(LocalDate entryDate) {
        this.entryDate = entryDate;
    }

    public LocalDate getDueDate() {
        return dueDate;
    }

    public void setDueDate(LocalDate dueDate) {
        this.dueDate = dueDate;
    }

    public LedgerStatus getStatus() {
        return status;
    }

    public void setStatus(LedgerStatus status) {
        this.status = status;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LocalDate getSettledDate() {
        return settledDate;
    }

    public void setSettledDate(LocalDate settledDate) {
        this.settledDate = settledDate;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }
}
