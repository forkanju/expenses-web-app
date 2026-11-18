package com.forkan.expenses.trip.entity;

import com.forkan.expenses.trip.enums.InvitationStatus;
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
import jakarta.persistence.UniqueConstraint;

import java.time.LocalDateTime;

@Entity
@Table(name = "trip_invitations",
        indexes = {
                @Index(name = "idx_trip_invitations_trip", columnList = "trip_id"),
                @Index(name = "idx_trip_invitations_email", columnList = "invited_email")
        },
        uniqueConstraints = {
                @UniqueConstraint(name = "uk_trip_invitations_token", columnNames = {"token"})
        }
)
public class TripInvitation {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "trip_id", nullable = false)
    private Long tripId;

    @Column(name = "trip_member_id")
    private Long tripMemberId;

    @Column(name = "invited_email")
    private String invitedEmail;

    @Column(nullable = false, length = 64, unique = true)
    private String token;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private InvitationStatus status = InvitationStatus.PENDING;

    @Column(name = "expires_at", nullable = false)
    private LocalDateTime expiresAt;

    @Column(name = "invited_by_user_id", nullable = false)
    private Long invitedByUserId;

    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    protected TripInvitation() {
    }

    public TripInvitation(Long tripId, Long tripMemberId, String invitedEmail, String token,
                          LocalDateTime expiresAt, Long invitedByUserId) {
        this.tripId = tripId;
        this.tripMemberId = tripMemberId;
        this.invitedEmail = invitedEmail;
        this.token = token;
        this.status = InvitationStatus.PENDING;
        this.expiresAt = (expiresAt != null) ? expiresAt : LocalDateTime.now().plusDays(7);
        this.invitedByUserId = invitedByUserId;
        this.createdAt = LocalDateTime.now();
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = LocalDateTime.now();
        }
        if (status == null) {
            status = InvitationStatus.PENDING;
        }
        if (expiresAt == null) {
            expiresAt = LocalDateTime.now().plusDays(7);
        }
    }

    public Long getId() {
        return id;
    }

    public Long getTripId() {
        return tripId;
    }

    public Long getTripMemberId() {
        return tripMemberId;
    }

    public void setTripMemberId(Long tripMemberId) {
        this.tripMemberId = tripMemberId;
    }

    public String getInvitedEmail() {
        return invitedEmail;
    }

    public String getToken() {
        return token;
    }

    public InvitationStatus getStatus() {
        return status;
    }

    public void setStatus(InvitationStatus status) {
        this.status = status;
    }

    public LocalDateTime getExpiresAt() {
        return expiresAt;
    }

    public Long getInvitedByUserId() {
        return invitedByUserId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isExpired() {
        return LocalDateTime.now().isAfter(expiresAt);
    }

    public boolean isPending() {
        return InvitationStatus.PENDING.equals(status) && !isExpired();
    }
}
