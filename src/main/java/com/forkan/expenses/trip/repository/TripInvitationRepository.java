package com.forkan.expenses.trip.repository;

import com.forkan.expenses.trip.entity.TripInvitation;
import com.forkan.expenses.trip.enums.InvitationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface TripInvitationRepository extends JpaRepository<TripInvitation, Long> {

    Optional<TripInvitation> findByToken(String token);

    List<TripInvitation> findByTripIdAndStatus(Long tripId, InvitationStatus status);

    List<TripInvitation> findByTripIdOrderByCreatedAtDesc(Long tripId);

    List<TripInvitation> findByInvitedEmailIgnoreCaseAndStatus(String invitedEmail, InvitationStatus status);

    @org.springframework.data.jpa.repository.Modifying
    @org.springframework.data.jpa.repository.Query("DELETE FROM TripInvitation i WHERE i.tripMemberId = :tripMemberId")
    void deleteByTripMemberId(@org.springframework.data.repository.query.Param("tripMemberId") Long tripMemberId);
}
