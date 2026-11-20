package com.forkan.expenses.trip.service;

import com.forkan.expenses.trip.dto.TripCreateRequest;
import com.forkan.expenses.trip.dto.TripResponse;
import com.forkan.expenses.trip.dto.TripUpdateRequest;
import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripExpense;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import com.forkan.expenses.trip.enums.TripStatus;
import com.forkan.expenses.trip.exception.TripValidationException;
import com.forkan.expenses.trip.repository.TripCategoryRepository;
import com.forkan.expenses.trip.repository.TripExpenseRepository;
import com.forkan.expenses.trip.repository.TripExpenseSplitRepository;
import com.forkan.expenses.trip.repository.TripInvitationRepository;
import com.forkan.expenses.trip.repository.TripMemberRepository;
import com.forkan.expenses.trip.repository.TripRepository;
import com.forkan.expenses.trip.repository.TripSettlementPaymentRepository;
import com.forkan.expenses.user.User;
import com.forkan.expenses.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
public class TripService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final TripRepository tripRepository;
    private final TripMemberRepository memberRepository;
    private final TripExpenseRepository expenseRepository;
    private final TripExpenseSplitRepository splitRepository;
    private final TripSettlementPaymentRepository settlementPaymentRepository;
    private final TripInvitationRepository invitationRepository;
    private final TripCategoryRepository categoryRepository;
    private final TripCategoryService categoryService;
    private final TripSecurityService securityService;
    private final UserRepository userRepository;

    public TripService(TripRepository tripRepository,
                       TripMemberRepository memberRepository,
                       TripExpenseRepository expenseRepository,
                       TripExpenseSplitRepository splitRepository,
                       TripSettlementPaymentRepository settlementPaymentRepository,
                       TripInvitationRepository invitationRepository,
                       TripCategoryRepository categoryRepository,
                       TripCategoryService categoryService,
                       TripSecurityService securityService,
                       UserRepository userRepository) {
        this.tripRepository = tripRepository;
        this.memberRepository = memberRepository;
        this.expenseRepository = expenseRepository;
        this.splitRepository = splitRepository;
        this.settlementPaymentRepository = settlementPaymentRepository;
        this.invitationRepository = invitationRepository;
        this.categoryRepository = categoryRepository;
        this.categoryService = categoryService;
        this.securityService = securityService;
        this.userRepository = userRepository;
    }

    @Transactional
    public TripResponse createTrip(TripCreateRequest request, Long currentUserId) {
        validateTripDates(request.startDate(), request.endDate());

        String currency = (request.currencyCode() != null && !request.currencyCode().isBlank())
                ? request.currencyCode().trim().toUpperCase() : "BDT";

        Trip trip = new Trip(
                request.name().trim(),
                request.description() != null ? request.description().trim() : null,
                request.destination() != null ? request.destination().trim() : null,
                request.startDate(),
                request.endDate(),
                currentUserId,
                currency
        );

        Trip savedTrip = tripRepository.save(trip);

        // Automatically add the creator as active OWNER member
        User creator = userRepository.findById(currentUserId).orElse(null);
        String displayName = (creator != null && creator.getName() != null && !creator.getName().isBlank())
                ? creator.getName() : "Owner";

        TripMember ownerMember = new TripMember(
                savedTrip.getId(),
                currentUserId,
                displayName,
                creator != null ? creator.getEmail() : null,
                null,
                TripMemberRole.OWNER,
                TripMemberStatus.ACTIVE
        );
        memberRepository.save(ownerMember);

        // Automatically initialize default categories for the new trip
        categoryService.initializeDefaultCategories(savedTrip.getId());

        return toResponse(savedTrip, currentUserId);
    }

    @Transactional(readOnly = true)
    public List<TripResponse> getAccessibleTrips(Long currentUserId) {
        List<Trip> trips = tripRepository.findAccessibleTripsForUser(currentUserId);
        List<TripResponse> responses = new ArrayList<>();
        for (Trip trip : trips) {
            responses.add(toResponse(trip, currentUserId));
        }
        return responses;
    }

    @Transactional(readOnly = true)
    public TripResponse getTrip(Long tripId, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);
        return toResponse(trip, currentUserId);
    }

    @Transactional
    public TripResponse updateTrip(Long tripId, TripUpdateRequest request, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        validateTripDates(request.startDate(), request.endDate());

        Trip trip = securityService.getTripOrThrow(tripId);
        String currency = (request.currencyCode() != null && !request.currencyCode().isBlank())
                ? request.currencyCode().trim().toUpperCase() : trip.getCurrencyCode();

        trip.update(
                request.name().trim(),
                request.description() != null ? request.description().trim() : null,
                request.destination() != null ? request.destination().trim() : null,
                request.startDate(),
                request.endDate(),
                currency
        );

        Trip saved = tripRepository.save(trip);
        return toResponse(saved, currentUserId);
    }

    @Transactional
    public TripResponse markCompleted(Long tripId, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);
        trip.markCompleted();
        Trip saved = tripRepository.save(trip);
        return toResponse(saved, currentUserId);
    }

    @Transactional
    public TripResponse reopenTrip(Long tripId, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);
        trip.reopen();
        Trip saved = tripRepository.save(trip);
        return toResponse(saved, currentUserId);
    }

    @Transactional
    public TripResponse cancelOrArchiveTrip(Long tripId, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);
        trip.cancel();
        Trip saved = tripRepository.save(trip);
        return toResponse(saved, currentUserId);
    }

    @Transactional
    public void deleteTrip(Long tripId, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        // 1. Delete all expense splits for expenses in this trip
        List<TripExpense> expenses = expenseRepository.findByTripIdOrderByExpenseDateDescCreatedAtDesc(tripId);
        for (TripExpense expense : expenses) {
            splitRepository.deleteByTripExpenseId(expense.getId());
        }

        // 2. Delete all expenses
        expenseRepository.deleteAll(expenses);

        // 3. Delete settlement payments
        settlementPaymentRepository.deleteAll(settlementPaymentRepository.findByTripIdOrderByPaymentDateDescCreatedAtDesc(tripId));

        // 4. Delete invitations
        invitationRepository.deleteAll(invitationRepository.findByTripIdOrderByCreatedAtDesc(tripId));

        // 5. Delete custom categories
        categoryRepository.deleteAll(categoryRepository.findByTripIdOrderByNameAsc(tripId));

        // 6. Delete members
        memberRepository.deleteAll(memberRepository.findByTripIdOrderByCreatedAtAsc(tripId));

        // 7. Delete trip entity
        tripRepository.delete(trip);
    }

    private void validateTripDates(java.time.LocalDate startDate, java.time.LocalDate endDate) {
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            throw new TripValidationException("End date cannot be earlier than start date");
        }
    }

    private TripResponse toResponse(Trip trip, Long currentUserId) {
        long memberCount = memberRepository.findByTripIdAndStatus(trip.getId(), TripMemberStatus.ACTIVE).size();
        boolean isOwner = securityService.isTripOwner(trip, currentUserId);

        Optional<TripMember> memberOpt = memberRepository.findByTripIdAndUserId(trip.getId(), currentUserId);
        if (memberOpt.isEmpty() && isOwner) {
            memberOpt = memberRepository.findByTripIdOrderByCreatedAtAsc(trip.getId()).stream()
                    .filter(m -> m.getRole() == TripMemberRole.OWNER)
                    .findFirst();
        }
        TripMemberRole userRole = memberOpt.map(TripMember::getRole).orElse(isOwner ? TripMemberRole.OWNER : null);

        BigDecimal paid = ZERO;
        BigDecimal share = ZERO;
        BigDecimal net = ZERO;

        if (memberOpt.isPresent()) {
            Long memberId = memberOpt.get().getId();
            BigDecimal p = expenseRepository.sumAmountByTripIdAndPaidByMemberId(trip.getId(), memberId);
            if (p != null) {
                paid = p.setScale(2, RoundingMode.HALF_UP);
            }
            BigDecimal s = splitRepository.sumShareAmountByTripIdAndMemberId(trip.getId(), memberId);
            if (s != null) {
                share = s.setScale(2, RoundingMode.HALF_UP);
            }
            net = paid.subtract(share).setScale(2, RoundingMode.HALF_UP);
        }

        BigDecimal totalCost = ZERO;
        BigDecimal tc = expenseRepository.sumAmountByTripId(trip.getId());
        if (tc != null) {
            totalCost = tc.setScale(2, RoundingMode.HALF_UP);
        }

        return new TripResponse(
                trip.getId(),
                trip.getName(),
                trip.getDescription(),
                trip.getDestination(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getCreatedByUserId(),
                trip.getCurrencyCode(),
                trip.getStatus(),
                trip.getCreatedAt(),
                trip.getUpdatedAt(),
                memberCount,
                isOwner,
                userRole,
                totalCost,
                paid,
                share,
                net
        );
    }
}
