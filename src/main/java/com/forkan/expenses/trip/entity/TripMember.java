package com.forkan.expenses.trip.entity;

import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;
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
import java.time.LocalDateTime;

@Entity
@Table(name = "trip_members", indexes = {
        @Index(name = "idx_trip_members_trip", columnList = "trip_id"),
        @Index(name = "idx_trip_members_user", columnList = "user_id")
})
public class TripMember {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_id", nullable = false)
    private Long tripId;

    @Column(name = "user_id")
    private Long userId;

    @Column(name = "display_name", nullable = false, length = 100)
    private String displayName;

    @Column(name = "invited_email", length = 255)
    private String invitedEmail;

    @Column(name = "target_budget", precision = 12, scale = 2)
    private BigDecimal targetBudget;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TripMemberRole role = TripMemberRole.MEMBER;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private TripMemberStatus status = TripMemberStatus.ACTIVE;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @Column(name = "joined_at")
    private LocalDateTime joinedAt;

    protected TripMember() {
    }

    public TripMember(Long tripId, Long userId, String displayName, String invitedEmail,
                      BigDecimal targetBudget, TripMemberRole role, TripMemberStatus status) {
        this.tripId = tripId;
        this.userId = userId;
        this.displayName = displayName;
        this.invitedEmail = invitedEmail;
        this.targetBudget = targetBudget;
        this.role = (role != null) ? role : TripMemberRole.MEMBER;
        this.status = (status != null) ? status : TripMemberStatus.ACTIVE;
        this.createdAt = LocalDateTime.now();
        if (this.status == TripMemberStatus.ACTIVE) {
            this.joinedAt = LocalDateTime.now();
        }
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (role == null) {
            role = TripMemberRole.MEMBER;
        }
        if (status == null) {
            status = TripMemberStatus.ACTIVE;
        }
    }

    public Long getId() {
        return id;
    }

    public Long getTripId() {
        return tripId;
    }

    public Long getUserId() {
        return userId;
    }

    public void setUserId(Long userId) {
        this.userId = userId;
    }

    public String getDisplayName() {
        return displayName;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public String getInvitedEmail() {
        return invitedEmail;
    }

    public void setInvitedEmail(String invitedEmail) {
        this.invitedEmail = invitedEmail;
    }

    public BigDecimal getTargetBudget() {
        return targetBudget;
    }

    public void setTargetBudget(BigDecimal targetBudget) {
        this.targetBudget = targetBudget;
    }

    public TripMemberRole getRole() {
        return role;
    }

    public void setRole(TripMemberRole role) {
        this.role = role;
    }

    public TripMemberStatus getStatus() {
        return status;
    }

    public void setStatus(TripMemberStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }

    public boolean isActive() {
        return TripMemberStatus.ACTIVE.equals(this.status);
    }

    public boolean isOwner() {
        return TripMemberRole.OWNER.equals(this.role);
    }

    public void activateForUser(Long userId) {
        this.userId = userId;
        this.status = TripMemberStatus.ACTIVE;
        this.joinedAt = LocalDateTime.now();
    }
}
