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
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "ledger_payments", indexes = {
        @Index(name = "idx_ledger_payment_entry", columnList = "ledger_entry_id"),
        @Index(name = "idx_ledger_payment_user", columnList = "user_id")
})
public class LedgerPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "ledger_entry_id", nullable = false)
    private Long ledgerEntryId;

    @Column(name = "user_id", length = 64, nullable = false)
    private String userId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    @Column(length = 500)
    private String note;

    @Enumerated(EnumType.STRING)
    @Column(name = "payment_type", nullable = false, length = 20)
    private LedgerPaymentType paymentType = LedgerPaymentType.SETTLEMENT;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    public LedgerPayment() {}

    public LedgerPayment(Long ledgerEntryId, String userId, BigDecimal amount, LocalDate paymentDate, String note) {
        this(ledgerEntryId, userId, amount, paymentDate, note, LedgerPaymentType.SETTLEMENT);
    }

    public LedgerPayment(Long ledgerEntryId, String userId, BigDecimal amount, LocalDate paymentDate, String note, LedgerPaymentType paymentType) {
        this.ledgerEntryId = ledgerEntryId;
        this.userId = userId;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.note = note;
        this.paymentType = paymentType != null ? paymentType : LedgerPaymentType.SETTLEMENT;
    }

    @PrePersist
    public void onPrePersist() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getLedgerEntryId() {
        return ledgerEntryId;
    }

    public void setLedgerEntryId(Long ledgerEntryId) {
        this.ledgerEntryId = ledgerEntryId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public void setAmount(BigDecimal amount) {
        this.amount = amount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public void setPaymentDate(LocalDate paymentDate) {
        this.paymentDate = paymentDate;
    }

    public String getNote() {
        return note;
    }

    public void setNote(String note) {
        this.note = note;
    }

    public LedgerPaymentType getPaymentType() {
        return paymentType;
    }

    public void setPaymentType(LedgerPaymentType paymentType) {
        this.paymentType = paymentType != null ? paymentType : LedgerPaymentType.SETTLEMENT;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
