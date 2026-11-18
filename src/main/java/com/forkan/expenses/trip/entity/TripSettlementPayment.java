package com.forkan.expenses.trip.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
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
@Table(name = "trip_settlement_payments", indexes = {
        @Index(name = "idx_trip_settlements_trip", columnList = "trip_id"),
        @Index(name = "idx_trip_settlements_payer", columnList = "payer_member_id"),
        @Index(name = "idx_trip_settlements_receiver", columnList = "receiver_member_id")
})
public class TripSettlementPayment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_id", nullable = false)
    private Long tripId;

    @Column(name = "payer_member_id", nullable = false)
    private Long payerMemberId;

    @Column(name = "receiver_member_id", nullable = false)
    private Long receiverMemberId;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "payment_date", nullable = false)
    private LocalDate paymentDate;

    @Column(length = 500)
    private String note;

    @Column(name = "recorded_by_user_id", nullable = false)
    private Long recordedByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TripSettlementPayment() {
    }

    public TripSettlementPayment(Long tripId, Long payerMemberId, Long receiverMemberId,
                                 BigDecimal amount, LocalDate paymentDate, String note, Long recordedByUserId) {
        this.tripId = tripId;
        this.payerMemberId = payerMemberId;
        this.receiverMemberId = receiverMemberId;
        this.amount = amount;
        this.paymentDate = paymentDate;
        this.note = note;
        this.recordedByUserId = recordedByUserId;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
    }

    public Long getId() {
        return id;
    }

    public Long getTripId() {
        return tripId;
    }

    public Long getPayerMemberId() {
        return payerMemberId;
    }

    public Long getReceiverMemberId() {
        return receiverMemberId;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public LocalDate getPaymentDate() {
        return paymentDate;
    }

    public String getNote() {
        return note;
    }

    public Long getRecordedByUserId() {
        return recordedByUserId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
