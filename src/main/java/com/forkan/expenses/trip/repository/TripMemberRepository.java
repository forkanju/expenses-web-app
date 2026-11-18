package com.forkan.expenses.trip.repository;

import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TripMemberRepository extends JpaRepository<TripMember, Long> {

    List<TripMember> findByTripIdOrderByCreatedAtAsc(Long tripId);

    List<TripMember> findByTripIdAndStatus(Long tripId, TripMemberStatus status);

    Optional<TripMember> findByTripIdAndUserId(Long tripId, Long userId);

    Optional<TripMember> findByTripIdAndUserIdAndStatus(Long tripId, Long userId, TripMemberStatus status);

    Optional<TripMember> findByTripIdAndInvitedEmailIgnoreCase(Long tripId, String invitedEmail);

    boolean existsByTripIdAndUserIdAndStatus(Long tripId, Long userId, TripMemberStatus status);

    boolean existsByTripIdAndDisplayNameIgnoreCase(Long tripId, String displayName);

    long countByTripIdAndRoleAndStatus(Long tripId, TripMemberRole role, TripMemberStatus status);
}
