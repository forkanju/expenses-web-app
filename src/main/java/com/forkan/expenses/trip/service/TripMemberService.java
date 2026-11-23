package com.forkan.expenses.trip.service;

import com.forkan.expenses.trip.dto.InvitationClaimResponse;
import com.forkan.expenses.trip.dto.InvitationPreviewResponse;
import com.forkan.expenses.trip.dto.TripInvitationRequest;
import com.forkan.expenses.trip.dto.TripInvitationResponse;
import com.forkan.expenses.trip.dto.TripMemberAddRequest;
import com.forkan.expenses.trip.dto.TripMemberResponse;
import com.forkan.expenses.trip.dto.TripMemberUpdateRequest;
import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripExpense;
import com.forkan.expenses.trip.entity.TripExpenseSplit;
import com.forkan.expenses.trip.entity.TripInvitation;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.InvitationStatus;
import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import com.forkan.expenses.trip.exception.TripAccessDeniedException;
import com.forkan.expenses.trip.exception.TripConflictException;
import com.forkan.expenses.trip.exception.TripMemberNotFoundException;
import com.forkan.expenses.trip.exception.TripValidationException;
import com.forkan.expenses.trip.repository.TripExpenseRepository;
import com.forkan.expenses.trip.repository.TripExpenseSplitRepository;
import com.forkan.expenses.trip.repository.TripInvitationRepository;
import com.forkan.expenses.trip.repository.TripMemberRepository;
import com.forkan.expenses.trip.repository.TripSettlementPaymentRepository;
import com.forkan.expenses.user.User;
import com.forkan.expenses.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TripMemberService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final TripMemberRepository memberRepository;
    private final TripInvitationRepository invitationRepository;
    private final TripExpenseRepository expenseRepository;
    private final TripExpenseSplitRepository splitRepository;
    private final TripSettlementPaymentRepository paymentRepository;
    private final UserRepository userRepository;
    private final TripSecurityService securityService;

    public TripMemberService(TripMemberRepository memberRepository,
                             TripInvitationRepository invitationRepository,
                             TripExpenseRepository expenseRepository,
                             TripExpenseSplitRepository splitRepository,
                             TripSettlementPaymentRepository paymentRepository,
                             UserRepository userRepository,
                             TripSecurityService securityService) {
        this.memberRepository = memberRepository;
        this.invitationRepository = invitationRepository;
        this.expenseRepository = expenseRepository;
        this.splitRepository = splitRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
        this.securityService = securityService;
    }

    @Transactional(readOnly = true)
    public List<TripMemberResponse> getMembers(Long tripId, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);

        List<TripMember> members = memberRepository.findByTripIdOrderByCreatedAtAsc(tripId).stream()
                .filter(m -> m.getStatus() == TripMemberStatus.ACTIVE)
                .toList();
        Set<Long> userIds = members.stream()
                .map(TripMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userRepository.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, Function.identity()));

        List<TripMemberResponse> responses = new ArrayList<>();
        for (TripMember m : members) {
            responses.add(buildMemberResponse(m, userMap.get(m.getUserId()), currentUserId));
        }

        return responses;
    }

    @Transactional
    public TripMemberResponse addMember(Long tripId, TripMemberAddRequest request, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot add members to a completed trip");
        }

        String displayName = request.displayName().trim();
        if (displayName.isBlank()) {
            throw new TripValidationException("Member display name cannot be blank");
        }

        // Check duplicate name within the trip
        if (memberRepository.existsByTripIdAndDisplayNameIgnoreCase(tripId, displayName)) {
            throw new TripConflictException("A member with the name '" + displayName + "' already exists in this trip");
        }

        Long linkedUserId = null;
        if (request.invitedEmail() != null && !request.invitedEmail().isBlank()) {
            String email = request.invitedEmail().trim().toLowerCase();
            Optional<User> existingUser = userRepository.findAll().stream()
                    .filter(u -> email.equalsIgnoreCase(u.getEmail()))
                    .findFirst();
            if (existingUser.isPresent()) {
                linkedUserId = existingUser.get().getId();
                // Check if user is already a member
                if (memberRepository.existsByTripIdAndUserIdAndStatus(tripId, linkedUserId, TripMemberStatus.ACTIVE)) {
                    throw new TripConflictException("User with email '" + email + "' is already an active member of this trip");
                }
            }
        }

        BigDecimal budget = request.targetBudget() != null ? request.targetBudget().setScale(2, RoundingMode.HALF_UP) : null;
        TripMemberRole role = request.role() != null ? request.role() : TripMemberRole.MEMBER;

        TripMember member = new TripMember(
                tripId,
                linkedUserId,
                displayName,
                request.invitedEmail() != null ? request.invitedEmail().trim() : null,
                budget,
                role,
                TripMemberStatus.ACTIVE
        );

        TripMember saved = memberRepository.save(member);
        User user = linkedUserId != null ? userRepository.findById(linkedUserId).orElse(null) : null;
        return buildMemberResponse(saved, user, currentUserId);
    }

    @Transactional
    public TripMemberResponse updateMember(Long tripId, Long memberId, TripMemberUpdateRequest request, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot update members in a completed trip");
        }

        TripMember member = memberRepository.findById(memberId)
                .filter(m -> m.getTripId().equals(tripId))
                .orElseThrow(() -> new TripMemberNotFoundException("Member not found with id: " + memberId));

        boolean isOwner = securityService.isTripOwner(trip, currentUserId);
        boolean isSelf = member.getUserId() != null && member.getUserId().equals(currentUserId);

        if (!isOwner && !isSelf) {
            throw new TripAccessDeniedException("You can only update your own member profile or you must be a trip owner");
        }

        if (request.displayName() != null && !request.displayName().isBlank()) {
            String newName = request.displayName().trim();
            if (!newName.equalsIgnoreCase(member.getDisplayName())
                    && memberRepository.existsByTripIdAndDisplayNameIgnoreCase(tripId, newName)) {
                throw new TripConflictException("A member with the name '" + newName + "' already exists in this trip");
            }
            member.setDisplayName(newName);
        }

        // Target budget can be updated by the member or owner (null removes target budget)
        member.setTargetBudget(request.targetBudget() != null ? request.targetBudget().setScale(2, RoundingMode.HALF_UP) : null);

        // Only owner can change member role
        if (isOwner && request.role() != null) {
            member.setRole(request.role());
        }

        TripMember saved = memberRepository.save(member);
        User user = saved.getUserId() != null ? userRepository.findById(saved.getUserId()).orElse(null) : null;
        return buildMemberResponse(saved, user, currentUserId);
    }

    @Transactional
    public void removeMember(Long tripId, Long memberId, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot remove members from a completed trip");
        }

        TripMember member = memberRepository.findById(memberId)
                .filter(m -> m.getTripId().equals(tripId))
                .orElseThrow(() -> new TripMemberNotFoundException("Member not found with id: " + memberId));

        // Prevent removing the sole owner
        if (TripMemberRole.OWNER.equals(member.getRole())) {
            long ownerCount = memberRepository.countByTripIdAndRoleAndStatus(tripId, TripMemberRole.OWNER, TripMemberStatus.ACTIVE);
            if (ownerCount <= 1) {
                throw new TripValidationException("Cannot remove the only owner of the trip. Assign another owner first.");
            }
        }

        // 1. Clean up any settlement payments involving this member
        paymentRepository.deleteByTripIdAndMemberId(tripId, memberId);

        // 2. Clean up any expenses paid upfront by this member (and their splits)
        List<TripExpense> expensesPaidByMember = expenseRepository.findByTripIdAndPaidByMemberIdOrderByExpenseDateDescCreatedAtDesc(tripId, memberId);
        for (TripExpense exp : expensesPaidByMember) {
            splitRepository.deleteByTripExpenseId(exp.getId());
            expenseRepository.delete(exp);
        }

        // 3. Remove this member from splits in OTHER expenses and rebalance splits
        List<TripExpenseSplit> memberSplits = splitRepository.findByTripMemberId(memberId);
        for (TripExpenseSplit ms : memberSplits) {
            Long expenseId = ms.getTripExpenseId();
            Optional<TripExpense> expOpt = expenseRepository.findById(expenseId);
            if (expOpt.isEmpty() || !expOpt.get().getTripId().equals(tripId)) {
                continue;
            }
            TripExpense exp = expOpt.get();

            List<TripExpenseSplit> allSplits = splitRepository.findByTripExpenseId(expenseId);
            List<Long> remainingParticipantIds = allSplits.stream()
                    .map(TripExpenseSplit::getTripMemberId)
                    .filter(id -> !id.equals(memberId))
                    .distinct()
                    .collect(Collectors.toList());

            splitRepository.deleteByTripExpenseId(expenseId);

            if (remainingParticipantIds.isEmpty()) {
                // If no other participants remain, the payer takes the full expense
                splitRepository.save(new TripExpenseSplit(expenseId, exp.getPaidByMemberId(), exp.getAmount()));
            } else {
                BigDecimal totalAmount = exp.getAmount().setScale(2, RoundingMode.HALF_UP);
                int count = remainingParticipantIds.size();
                BigDecimal baseShare = totalAmount.divide(BigDecimal.valueOf(count), 2, RoundingMode.DOWN);
                BigDecimal remainder = totalAmount.subtract(baseShare.multiply(BigDecimal.valueOf(count)));
                int remainderCents = remainder.multiply(BigDecimal.valueOf(100)).intValue();

                List<TripExpenseSplit> newSplits = new ArrayList<>();
                for (int i = 0; i < count; i++) {
                    Long pid = remainingParticipantIds.get(i);
                    BigDecimal share = baseShare;
                    if (i < remainderCents) {
                        share = share.add(new BigDecimal("0.01"));
                    }
                    newSplits.add(new TripExpenseSplit(expenseId, pid, share));
                }
                splitRepository.saveAll(newSplits);
            }
        }

        // 4. Clean up any invitations tied to this member
        invitationRepository.deleteByTripMemberId(memberId);

        // 5. Delete member record
        memberRepository.delete(member);
    }

    @Transactional
    public TripInvitationResponse createInvitation(Long tripId, TripInvitationRequest request, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot invite members to a completed trip");
        }

        String email = request.invitedEmail() != null ? request.invitedEmail().trim().toLowerCase() : null;
        String token = UUID.randomUUID().toString().replace("-", "");

        // If email given, check if already active member
        if (email != null && !email.isBlank()) {
            Optional<User> uOpt = userRepository.findAll().stream()
                    .filter(u -> email.equalsIgnoreCase(u.getEmail()))
                    .findFirst();
            if (uOpt.isPresent() && memberRepository.existsByTripIdAndUserIdAndStatus(tripId, uOpt.get().getId(), TripMemberStatus.ACTIVE)) {
                throw new TripConflictException("User with email '" + email + "' is already an active member of this trip");
            }
        }

        TripInvitation invitation = new TripInvitation(
                tripId,
                null,
                email,
                token,
                LocalDateTime.now().plusDays(7),
                currentUserId
        );

        TripInvitation saved = invitationRepository.save(invitation);

        return toInvitationResponse(saved, trip.getName());
    }

    @Transactional(readOnly = true)
    public List<TripInvitationResponse> getPendingInvitations(Long tripId, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        return invitationRepository.findByTripIdOrderByCreatedAtDesc(tripId).stream()
                .filter(TripInvitation::isPending)
                .map(inv -> toInvitationResponse(inv, trip.getName()))
                .toList();
    }

    @Transactional
    public void cancelInvitation(Long tripId, Long invitationId, Long currentUserId) {
        securityService.requireOwner(tripId, currentUserId);

        TripInvitation invitation = invitationRepository.findById(invitationId)
                .filter(inv -> inv.getTripId().equals(tripId))
                .orElseThrow(() -> new TripValidationException("Invitation not found with id: " + invitationId));

        invitation.setStatus(InvitationStatus.CANCELLED);
        invitationRepository.save(invitation);
    }

    @Transactional(readOnly = true)
    public InvitationPreviewResponse previewInvitation(String token, Long currentUserId) {
        TripInvitation invitation = invitationRepository.findByToken(token)
                .orElseThrow(() -> new TripValidationException("Invalid invitation link"));

        Trip trip = securityService.getTripOrThrow(invitation.getTripId());
        User inviter = userRepository.findById(invitation.getInvitedByUserId()).orElse(null);

        boolean isAlreadyMember = currentUserId != null &&
                memberRepository.existsByTripIdAndUserIdAndStatus(trip.getId(), currentUserId, TripMemberStatus.ACTIVE);

        return new InvitationPreviewResponse(
                token,
                trip.getId(),
                trip.getName(),
                trip.getDestination(),
                trip.getStartDate(),
                trip.getEndDate(),
                inviter != null ? inviter.getName() : "A trip member",
                invitation.getInvitedEmail(),
                invitation.isExpired() || !InvitationStatus.PENDING.equals(invitation.getStatus()),
                isAlreadyMember
        );
    }

    @Transactional
    public InvitationClaimResponse acceptInvitation(String token, Long currentUserId) {
        if (currentUserId == null) {
            throw new TripAccessDeniedException("Must be authenticated to accept an invitation");
        }

        TripInvitation invitation = invitationRepository.findByToken(token)
                .orElseThrow(() -> new TripValidationException("Invalid invitation link"));

        if (!invitation.isPending()) {
            throw new TripValidationException("This invitation is no longer active or has expired");
        }

        Trip trip = securityService.getTripOrThrow(invitation.getTripId());
        User currentUser = userRepository.findById(currentUserId)
                .orElseThrow(() -> new TripAccessDeniedException("Authenticated user record not found"));

        // Check if already an active member
        if (memberRepository.existsByTripIdAndUserIdAndStatus(trip.getId(), currentUserId, TripMemberStatus.ACTIVE)) {
            invitation.setStatus(InvitationStatus.ACCEPTED);
            invitationRepository.save(invitation);
            TripMember existing = memberRepository.findByTripIdAndUserId(trip.getId(), currentUserId).orElseThrow();
            return new InvitationClaimResponse(true, trip.getId(), trip.getName(), existing.getId(), "You are already a member of this trip");
        }

        // Link existing pending member with matching email or create new member
        Optional<TripMember> pendingMember = Optional.empty();
        if (invitation.getInvitedEmail() != null && !invitation.getInvitedEmail().isBlank()) {
            pendingMember = memberRepository.findByTripIdAndInvitedEmailIgnoreCase(trip.getId(), invitation.getInvitedEmail());
        }

        TripMember member;
        if (pendingMember.isPresent()) {
            member = pendingMember.get();
            member.activateForUser(currentUserId);
            if (currentUser.getName() != null && !currentUser.getName().isBlank()) {
                member.setDisplayName(currentUser.getName());
            }
        } else {
            String displayName = currentUser.getName() != null && !currentUser.getName().isBlank()
                    ? currentUser.getName() : "Member " + currentUser.getId();

            // Handle name collision
            if (memberRepository.existsByTripIdAndDisplayNameIgnoreCase(trip.getId(), displayName)) {
                displayName = displayName + " (" + currentUser.getId() + ")";
            }

            member = new TripMember(
                    trip.getId(),
                    currentUserId,
                    displayName,
                    currentUser.getEmail(),
                    null,
                    TripMemberRole.MEMBER,
                    TripMemberStatus.ACTIVE
            );
        }

        TripMember savedMember = memberRepository.save(member);
        invitation.setStatus(InvitationStatus.ACCEPTED);
        invitation.setTripMemberId(savedMember.getId());
        invitationRepository.save(invitation);

        return new InvitationClaimResponse(true, trip.getId(), trip.getName(), savedMember.getId(), "Successfully joined trip " + trip.getName());
    }

    @Transactional
    public void declineInvitation(String token, Long currentUserId) {
        TripInvitation invitation = invitationRepository.findByToken(token)
                .orElseThrow(() -> new TripValidationException("Invalid invitation link"));

        if (invitation.isPending()) {
            invitation.setStatus(InvitationStatus.DECLINED);
            invitationRepository.save(invitation);
        }
    }

    private TripMemberResponse buildMemberResponse(TripMember m, User user, Long currentUserId) {
        BigDecimal paid = expenseRepository.sumAmountByTripIdAndPaidByMemberId(m.getTripId(), m.getId()) != null
                ? expenseRepository.sumAmountByTripIdAndPaidByMemberId(m.getTripId(), m.getId()).setScale(2, RoundingMode.HALF_UP)
                : ZERO;
        BigDecimal share = splitRepository.sumShareAmountByTripIdAndMemberId(m.getTripId(), m.getId()) != null
                ? splitRepository.sumShareAmountByTripIdAndMemberId(m.getTripId(), m.getId()).setScale(2, RoundingMode.HALF_UP)
                : ZERO;
        BigDecimal net = paid.subtract(share).setScale(2, RoundingMode.HALF_UP);

        BigDecimal remaining = null;
        BigDecimal overspent = null;

        if (m.getTargetBudget() != null) {
            BigDecimal budget = m.getTargetBudget();
            if (paid.compareTo(budget) <= 0) {
                remaining = budget.subtract(paid).setScale(2, RoundingMode.HALF_UP);
                overspent = ZERO;
            } else {
                remaining = ZERO;
                overspent = paid.subtract(budget).setScale(2, RoundingMode.HALF_UP);
            }
        }

        boolean isCurrent = m.getUserId() != null && m.getUserId().equals(currentUserId);
        String pictureUrl = user != null ? user.getPictureUrl() : null;

        return new TripMemberResponse(
                m.getId(),
                m.getTripId(),
                m.getUserId(),
                m.getDisplayName(),
                m.getInvitedEmail(),
                m.getTargetBudget(),
                m.getRole(),
                m.getStatus(),
                m.getCreatedAt(),
                m.getJoinedAt(),
                pictureUrl,
                isCurrent,
                paid,
                share,
                net,
                remaining,
                overspent
        );
    }

    private TripInvitationResponse toInvitationResponse(TripInvitation inv, String tripName) {
        return new TripInvitationResponse(
                inv.getId(),
                inv.getTripId(),
                tripName,
                inv.getTripMemberId(),
                inv.getInvitedEmail(),
                inv.getToken(),
                inv.getStatus(),
                inv.getExpiresAt(),
                "/trips/invite/" + inv.getToken(),
                inv.getCreatedAt()
        );
    }
}
