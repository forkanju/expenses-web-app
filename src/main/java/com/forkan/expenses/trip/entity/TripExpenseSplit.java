package com.forkan.expenses.trip.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Index;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name = "trip_expense_splits",
        indexes = {
                @Index(name = "idx_trip_splits_expense", columnList = "trip_expense_id"),
                @Index(name = "idx_trip_splits_member", columnList = "trip_member_id")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_trip_splits_expense_member", columnNames = {"trip_expense_id", "trip_member_id"})
        }
)
public class TripExpenseSplit {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_expense_id", nullable = false)
    private Long tripExpenseId;

    @Column(name = "trip_member_id", nullable = false)
    private Long tripMemberId;

    @Column(name = "share_amount", nullable = false, precision = 12, scale = 2)
    private BigDecimal shareAmount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TripExpenseSplit() {
    }

    public TripExpenseSplit(Long tripExpenseId, Long tripMemberId, BigDecimal shareAmount) {
        this.tripExpenseId = tripExpenseId;
        this.tripMemberId = tripMemberId;
        this.shareAmount = shareAmount;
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

    public Long getTripExpenseId() {
        return tripExpenseId;
    }

    public Long getTripMemberId() {
        return tripMemberId;
    }

    public BigDecimal getShareAmount() {
        return shareAmount;
    }

    public void setShareAmount(BigDecimal shareAmount) {
        this.shareAmount = shareAmount;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
