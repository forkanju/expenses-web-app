package com.forkan.expenses.trip.entity;

import com.forkan.expenses.trip.enums.SplitType;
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
@Table(name = "trip_expenses", indexes = {
        @Index(name = "idx_trip_expenses_trip", columnList = "trip_id"),
        @Index(name = "idx_trip_expenses_payer", columnList = "paid_by_member_id"),
        @Index(name = "idx_trip_expenses_category", columnList = "category_id")
})
public class TripExpense {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_id", nullable = false)
    private Long tripId;

    @Column(name = "paid_by_member_id", nullable = false)
    private Long paidByMemberId;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(length = 150)
    private String title;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal amount;

    @Column(name = "category_id", nullable = false)
    private Long categoryId;

    @Column(length = 500)
    private String note;

    @Column(name = "expense_date", nullable = false)
    private LocalDate expenseDate;

    @Enumerated(EnumType.STRING)
    @Column(name = "split_type", nullable = false, length = 20)
    private SplitType splitType = SplitType.EQUAL;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected TripExpense() {
    }

    public TripExpense(Long tripId, Long paidByMemberId, Long createdByUserId, String title,
                       BigDecimal amount, Long categoryId, String note, LocalDate expenseDate, SplitType splitType) {
        this.tripId = tripId;
        this.paidByMemberId = paidByMemberId;
        this.createdByUserId = createdByUserId;
        this.title = title;
        this.amount = amount;
        this.categoryId = categoryId;
        this.note = note;
        this.expenseDate = expenseDate;
        this.splitType = (splitType != null) ? splitType : SplitType.EQUAL;
        this.createdAt = LocalDateTime.now();
        this.updatedAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (updatedAt == null) {
            updatedAt = LocalDateTime.now();
        }
        if (splitType == null) {
            splitType = SplitType.EQUAL;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Long getTripId() {
        return tripId;
    }

    public Long getPaidByMemberId() {
        return paidByMemberId;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public String getTitle() {
        return title;
    }

    public BigDecimal getAmount() {
        return amount;
    }

    public Long getCategoryId() {
        return categoryId;
    }

    public String getNote() {
        return note;
    }

    public LocalDate getExpenseDate() {
        return expenseDate;
    }

    public SplitType getSplitType() {
        return splitType;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void update(Long paidByMemberId, String title, BigDecimal amount,
                       Long categoryId, String note, LocalDate expenseDate, SplitType splitType) {
        this.paidByMemberId = paidByMemberId;
        this.title = title;
        this.amount = amount;
        this.categoryId = categoryId;
        this.note = note;
        this.expenseDate = expenseDate;
        if (splitType != null) {
            this.splitType = splitType;
        }
        this.updatedAt = LocalDateTime.now();
    }
}
