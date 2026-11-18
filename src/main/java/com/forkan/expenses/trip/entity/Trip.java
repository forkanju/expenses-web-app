package com.forkan.expenses.trip.entity;

import com.forkan.expenses.trip.enums.TripStatus;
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

import java.time.LocalDate;
import java.time.LocalDateTime;

@Entity
@Table(name = "trips", indexes = {
        @Index(name = "idx_trips_created_by", columnList = "created_by_user_id"),
        @Index(name = "idx_trips_status", columnList = "status")
})
public class Trip {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(length = 500)
    private String description;

    @Column(length = 150)
    private String destination;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "created_by_user_id", nullable = false)
    private Long createdByUserId;

    @Column(name = "currency_code", length = 10, nullable = false)
    private String currencyCode = "BDT";

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TripStatus status = TripStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt;

    protected Trip() {
    }

    public Trip(String name, String description, String destination, LocalDate startDate, LocalDate endDate,
                Long createdByUserId, String currencyCode) {
        this.name = name;
        this.description = description;
        this.destination = destination;
        this.startDate = startDate;
        this.endDate = endDate;
        this.createdByUserId = createdByUserId;
        this.currencyCode = (currencyCode != null && !currencyCode.isBlank()) ? currencyCode : "BDT";
        this.status = TripStatus.ACTIVE;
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
        if (currencyCode == null || currencyCode.isBlank()) {
            currencyCode = "BDT";
        }
        if (status == null) {
            status = TripStatus.ACTIVE;
        }
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public String getDestination() {
        return destination;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public Long getCreatedByUserId() {
        return createdByUserId;
    }

    public String getCurrencyCode() {
        return currencyCode;
    }

    public TripStatus getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void update(String name, String description, String destination, LocalDate startDate, LocalDate endDate, String currencyCode) {
        this.name = name;
        this.description = description;
        this.destination = destination;
        this.startDate = startDate;
        this.endDate = endDate;
        if (currencyCode != null && !currencyCode.isBlank()) {
            this.currencyCode = currencyCode;
        }
        this.updatedAt = LocalDateTime.now();
    }

    public void markCompleted() {
        this.status = TripStatus.COMPLETED;
        this.updatedAt = LocalDateTime.now();
    }

    public void reopen() {
        this.status = TripStatus.ACTIVE;
        this.updatedAt = LocalDateTime.now();
    }

    public void cancel() {
        this.status = TripStatus.CANCELLED;
        this.updatedAt = LocalDateTime.now();
    }

    public boolean isActive() {
        return TripStatus.ACTIVE.equals(this.status);
    }

    public boolean isCompleted() {
        return TripStatus.COMPLETED.equals(this.status);
    }
}
