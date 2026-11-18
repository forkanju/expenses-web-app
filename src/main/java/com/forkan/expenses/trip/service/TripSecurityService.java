package com.forkan.expenses.trip.service;

import com.forkan.expenses.security.AuthenticatedUserProvider;
import com.forkan.expenses.security.CurrentUser;
import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import com.forkan.expenses.trip.exception.TripAccessDeniedException;
import com.forkan.expenses.trip.exception.TripNotFoundException;
import com.forkan.expenses.trip.repository.TripMemberRepository;
import com.forkan.expenses.trip.repository.TripRepository;
import com.forkan.expenses.user.User;
import com.forkan.expenses.user.UserService;
import org.springframework.stereotype.Service;

import java.util.Optional;

@Service
public class TripSecurityService {

    private final AuthenticatedUserProvider authenticatedUserProvider;
    private final UserService userService;
    private final TripRepository tripRepository;
    private final TripMemberRepository tripMemberRepository;

    public TripSecurityService(AuthenticatedUserProvider authenticatedUserProvider,
                               UserService userService,
                               TripRepository tripRepository,
                               TripMemberRepository tripMemberRepository) {
        this.authenticatedUserProvider = authenticatedUserProvider;
        this.userService = userService;
        this.tripRepository = tripRepository;
        this.tripMemberRepository = tripMemberRepository;
    }

    public User getCurrentDbUser() {
        CurrentUser cu = authenticatedUserProvider.getCurrentUser()
                .orElseThrow(() -> new TripAccessDeniedException("User is not authenticated"));

        return userService.findByGoogleSub(cu.sub())
                .orElseGet(() -> userService.processOAuthLogin(
                        cu.sub(),
                        cu.email(),
                        cu.name(),
                        cu.picture(),
                        true
                ));
    }

    public Trip getTripOrThrow(Long tripId) {
        return tripRepository.findById(tripId)
                .orElseThrow(() -> new TripNotFoundException("Trip not found with id: " + tripId));
    }

    public Optional<TripMember> findMemberForUser(Long tripId, Long userId) {
        return tripMemberRepository.findByTripIdAndUserId(tripId, userId);
    }

    public TripMember requireActiveMember(Long tripId, Long userId) {
        Trip trip = getTripOrThrow(tripId);
        return tripMemberRepository.findByTripIdAndUserId(tripId, userId)
                .filter(m -> TripMemberStatus.ACTIVE.equals(m.getStatus()))
                .orElseGet(() -> {
                    // If user is trip creator, ensure they are owner member
                    if (trip.getCreatedByUserId().equals(userId)) {
                        return tripMemberRepository.findByTripIdAndUserId(tripId, userId)
                                .orElseThrow(() -> new TripAccessDeniedException("Access denied: You are not an active member of this trip"));
                    }
                    throw new TripAccessDeniedException("Access denied: You are not an active member of this trip");
                });
    }

    public TripMember requireOwner(Long tripId, Long userId) {
        Trip trip = getTripOrThrow(tripId);
        TripMember member = tripMemberRepository.findByTripIdAndUserId(tripId, userId)
                .filter(m -> TripMemberStatus.ACTIVE.equals(m.getStatus()))
                .orElse(null);

        boolean isTripCreator = trip.getCreatedByUserId().equals(userId);
        boolean isOwnerMember = member != null && TripMemberRole.OWNER.equals(member.getRole());

        if (!isTripCreator && !isOwnerMember) {
            throw new TripAccessDeniedException("Access denied: Only trip owners can perform this action");
        }

        return member;
    }

    public boolean isTripOwner(Trip trip, Long userId) {
        if (trip.getCreatedByUserId().equals(userId)) {
            return true;
        }
        return tripMemberRepository.findByTripIdAndUserId(trip.getId(), userId)
                .map(m -> TripMemberRole.OWNER.equals(m.getRole()) && TripMemberStatus.ACTIVE.equals(m.getStatus()))
                .orElse(false);
    }
}
