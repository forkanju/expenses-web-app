package com.forkan.expenses.trip.service;

import com.forkan.expenses.trip.dto.TripExpenseCreateRequest;
import com.forkan.expenses.trip.dto.TripExpenseResponse;
import com.forkan.expenses.trip.dto.TripExpenseSplitResponse;
import com.forkan.expenses.trip.dto.TripExpenseUpdateRequest;
import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripCategory;
import com.forkan.expenses.trip.entity.TripExpense;
import com.forkan.expenses.trip.entity.TripExpenseSplit;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import com.forkan.expenses.trip.exception.TripAccessDeniedException;
import com.forkan.expenses.trip.exception.TripExpenseNotFoundException;
import com.forkan.expenses.trip.exception.TripMemberNotFoundException;
import com.forkan.expenses.trip.exception.TripValidationException;
import com.forkan.expenses.trip.repository.TripCategoryRepository;
import com.forkan.expenses.trip.repository.TripExpenseRepository;
import com.forkan.expenses.trip.repository.TripExpenseSplitRepository;
import com.forkan.expenses.trip.repository.TripMemberRepository;
import com.forkan.expenses.user.User;
import com.forkan.expenses.user.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TripExpenseService {

    private final TripExpenseRepository expenseRepository;
    private final TripExpenseSplitRepository splitRepository;
    private final TripMemberRepository memberRepository;
    private final TripCategoryRepository categoryRepository;
    private final TripSplitService splitService;
    private final TripCategoryService categoryService;
    private final TripSecurityService securityService;
    private final UserRepository userRepository;

    public TripExpenseService(TripExpenseRepository expenseRepository,
                              TripExpenseSplitRepository splitRepository,
                              TripMemberRepository memberRepository,
                              TripCategoryRepository categoryRepository,
                              TripSplitService splitService,
                              TripCategoryService categoryService,
                              TripSecurityService securityService,
                              UserRepository userRepository) {
        this.expenseRepository = expenseRepository;
        this.splitRepository = splitRepository;
        this.memberRepository = memberRepository;
        this.categoryRepository = categoryRepository;
        this.splitService = splitService;
        this.categoryService = categoryService;
        this.securityService = securityService;
        this.userRepository = userRepository;
    }

    @Transactional
    public TripExpenseResponse createExpense(Long tripId, TripExpenseCreateRequest request, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot add expenses to a completed trip");
        }

        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new TripValidationException("Expense amount must be greater than zero");
        }

        // Validate payer belongs to this trip
        TripMember payer = memberRepository.findById(request.paidByMemberId())
                .filter(m -> m.getTripId().equals(tripId))
                .orElseThrow(() -> new TripMemberNotFoundException("Payer member not found in this trip"));

        boolean isOwner = securityService.isTripOwner(trip, currentUserId);
        if (!isOwner) {
            TripMember currentMember = memberRepository.findByTripIdAndUserIdAndStatus(tripId, currentUserId, TripMemberStatus.ACTIVE)
                    .orElseThrow(() -> new TripAccessDeniedException("Active member profile not found for this trip"));
            if (!payer.getId().equals(currentMember.getId())) {
                throw new TripAccessDeniedException("Trip members can only insert expenses paid by themselves");
            }
        }

        // Validate category belongs to this trip
        TripCategory category = categoryService.getCategoryOrThrow(tripId, request.categoryId());

        // Validate participants and calculate splits (default to all active members if not specified)
        List<TripMember> activeMembers = memberRepository.findByTripIdAndStatus(tripId, TripMemberStatus.ACTIVE);
        BigDecimal normalizedAmount = request.amount().setScale(2, RoundingMode.HALF_UP);
        List<Long> participants = (request.participantMemberIds() != null && !request.participantMemberIds().isEmpty())
                ? request.participantMemberIds()
                : activeMembers.stream().map(TripMember::getId).toList();

        // Pre-validate splits
        splitService.calculateSplits(
                null,
                normalizedAmount,
                request.splitType(),
                participants,
                request.customSplits(),
                activeMembers
        );

        TripExpense expense = new TripExpense(
                tripId,
                payer.getId(),
                currentUserId,
                request.title() != null ? request.title().trim() : null,
                normalizedAmount,
                category.getId(),
                request.note() != null ? request.note().trim() : null,
                request.expenseDate(),
                request.splitType()
        );

        TripExpense savedExpense = expenseRepository.save(expense);

        // Save calculated splits with actual expense ID
        List<TripExpenseSplit> splits = splitService.calculateSplits(
                savedExpense.getId(),
                normalizedAmount,
                request.splitType(),
                participants,
                request.customSplits(),
                activeMembers
        );

        List<TripExpenseSplit> savedSplits = splitRepository.saveAll(splits);

        return buildExpenseResponse(savedExpense, savedSplits, trip, currentUserId);
    }

    @Transactional
    public TripExpenseResponse updateExpense(Long tripId, Long expenseId, TripExpenseUpdateRequest request, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot modify expenses in a completed trip");
        }

        TripExpense expense = expenseRepository.findById(expenseId)
                .filter(e -> e.getTripId().equals(tripId))
                .orElseThrow(() -> new TripExpenseNotFoundException("Expense not found with id: " + expenseId));

        boolean isOwner = securityService.isTripOwner(trip, currentUserId);
        TripMember currentMember = memberRepository.findByTripIdAndUserIdAndStatus(tripId, currentUserId, TripMemberStatus.ACTIVE).orElse(null);
        boolean isSelfExpense = expense.getCreatedByUserId().equals(currentUserId)
                || (currentMember != null && expense.getPaidByMemberId().equals(currentMember.getId()));

        if (!isOwner && !isSelfExpense) {
            throw new TripAccessDeniedException("You can only edit your own expenses or you must be a trip owner");
        }

        if (request.amount() == null || request.amount().compareTo(BigDecimal.ZERO) <= 0) {
            throw new TripValidationException("Expense amount must be greater than zero");
        }

        TripMember payer = memberRepository.findById(request.paidByMemberId())
                .filter(m -> m.getTripId().equals(tripId))
                .orElseThrow(() -> new TripMemberNotFoundException("Payer member not found in this trip"));

        if (!isOwner && currentMember != null && !payer.getId().equals(currentMember.getId())) {
            throw new TripAccessDeniedException("Trip members can only record expenses paid by themselves");
        }

        TripCategory category = categoryService.getCategoryOrThrow(tripId, request.categoryId());

        List<TripMember> activeMembers = memberRepository.findByTripIdAndStatus(tripId, TripMemberStatus.ACTIVE);
        BigDecimal normalizedAmount = request.amount().setScale(2, RoundingMode.HALF_UP);

        List<Long> participantIds = (request.participantMemberIds() == null || request.participantMemberIds().isEmpty())
                ? activeMembers.stream().map(TripMember::getId).toList()
                : request.participantMemberIds();

        // Calculate new splits
        List<TripExpenseSplit> newSplits = splitService.calculateSplits(
                expense.getId(),
                normalizedAmount,
                request.splitType(),
                participantIds,
                request.customSplits(),
                activeMembers
        );

        // Update expense entity
        expense.update(
                payer.getId(),
                request.title() != null ? request.title().trim() : null,
                normalizedAmount,
                category.getId(),
                request.note() != null ? request.note().trim() : null,
                request.expenseDate(),
                request.splitType()
        );

        TripExpense savedExpense = expenseRepository.save(expense);

        // Replace splits: delete old splits and insert new splits
        splitRepository.deleteByTripExpenseId(expense.getId());
        List<TripExpenseSplit> savedSplits = splitRepository.saveAll(newSplits);

        return buildExpenseResponse(savedExpense, savedSplits, trip, currentUserId);
    }

    @Transactional
    public void deleteExpense(Long tripId, Long expenseId, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot delete expenses from a completed trip");
        }

        TripExpense expense = expenseRepository.findById(expenseId)
                .filter(e -> e.getTripId().equals(tripId))
                .orElseThrow(() -> new TripExpenseNotFoundException("Expense not found with id: " + expenseId));

        boolean isOwner = securityService.isTripOwner(trip, currentUserId);
        TripMember currentMember = memberRepository.findByTripIdAndUserIdAndStatus(tripId, currentUserId, TripMemberStatus.ACTIVE).orElse(null);
        boolean isSelfExpense = expense.getCreatedByUserId().equals(currentUserId)
                || (currentMember != null && expense.getPaidByMemberId().equals(currentMember.getId()));

        if (!isOwner && !isSelfExpense) {
            throw new TripAccessDeniedException("You can only delete your own expenses or you must be a trip owner");
        }

        splitRepository.deleteByTripExpenseId(expense.getId());
        expenseRepository.delete(expense);
    }

    @Transactional(readOnly = true)
    public TripExpenseResponse getExpense(Long tripId, Long expenseId, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        TripExpense expense = expenseRepository.findById(expenseId)
                .filter(e -> e.getTripId().equals(tripId))
                .orElseThrow(() -> new TripExpenseNotFoundException("Expense not found with id: " + expenseId));

        List<TripExpenseSplit> splits = splitRepository.findByTripExpenseId(expense.getId());
        return buildExpenseResponse(expense, splits, trip, currentUserId);
    }

    @Transactional(readOnly = true)
    public List<TripExpenseResponse> getExpenses(Long tripId, Long categoryId, Long paidByMemberId,
                                                LocalDate from, LocalDate to, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        List<TripExpense> expenses;
        if (categoryId != null) {
            expenses = expenseRepository.findByTripIdAndCategoryIdOrderByExpenseDateDescCreatedAtDesc(tripId, categoryId);
        } else if (paidByMemberId != null) {
            expenses = expenseRepository.findByTripIdAndPaidByMemberIdOrderByExpenseDateDescCreatedAtDesc(tripId, paidByMemberId);
        } else if (from != null && to != null) {
            expenses = expenseRepository.findByTripIdAndExpenseDateBetweenOrderByExpenseDateDescCreatedAtDesc(tripId, from, to);
        } else {
            expenses = expenseRepository.findByTripIdOrderByExpenseDateDescCreatedAtDesc(tripId);
        }

        if (expenses.isEmpty()) {
            return List.of();
        }

        List<Long> expenseIds = expenses.stream().map(TripExpense::getId).toList();
        List<TripExpenseSplit> allSplits = splitRepository.findByTripExpenseIdIn(expenseIds);
        Map<Long, List<TripExpenseSplit>> splitsByExpense = allSplits.stream()
                .collect(Collectors.groupingBy(TripExpenseSplit::getTripExpenseId));

        return buildExpenseResponses(expenses, splitsByExpense, trip, currentUserId);
    }

    private TripExpenseResponse buildExpenseResponse(TripExpense exp, List<TripExpenseSplit> splits, Trip trip, Long currentUserId) {
        return buildExpenseResponses(List.of(exp), Map.of(exp.getId(), splits), trip, currentUserId).get(0);
    }

    private List<TripExpenseResponse> buildExpenseResponses(List<TripExpense> expenses,
                                                            Map<Long, List<TripExpenseSplit>> splitsByExpense,
                                                            Trip trip,
                                                            Long currentUserId) {
        Long tripId = trip.getId();
        boolean isOwner = securityService.isTripOwner(trip, currentUserId);
        TripMember currentMember = memberRepository.findByTripIdAndUserIdAndStatus(tripId, currentUserId, TripMemberStatus.ACTIVE).orElse(null);

        // Fetch supporting maps
        Map<Long, TripMember> memberMap = memberRepository.findByTripIdOrderByCreatedAtAsc(tripId).stream()
                .collect(Collectors.toMap(TripMember::getId, Function.identity()));

        Map<Long, TripCategory> categoryMap = categoryRepository.findByTripIdOrderByNameAsc(tripId).stream()
                .collect(Collectors.toMap(TripCategory::getId, Function.identity()));

        Set<Long> userIds = memberMap.values().stream()
                .map(TripMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());

        // Also add createdBy user IDs
        expenses.forEach(e -> userIds.add(e.getCreatedByUserId()));

        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userRepository.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, Function.identity()));

        List<TripExpenseResponse> result = new ArrayList<>();
        for (TripExpense e : expenses) {
            TripMember payer = memberMap.get(e.getPaidByMemberId());
            User payerUser = (payer != null && payer.getUserId() != null) ? userMap.get(payer.getUserId()) : null;
            User creatorUser = userMap.get(e.getCreatedByUserId());
            TripCategory category = categoryMap.get(e.getCategoryId());

            boolean isSelfExpense = e.getCreatedByUserId().equals(currentUserId)
                    || (currentMember != null && e.getPaidByMemberId().equals(currentMember.getId()));

            boolean canEdit = !trip.isCompleted() && (isOwner || isSelfExpense);
            boolean canDelete = !trip.isCompleted() && (isOwner || isSelfExpense);

            List<TripExpenseSplit> expenseSplits = splitsByExpense.getOrDefault(e.getId(), List.of());
            List<TripExpenseSplitResponse> splitResponses = new ArrayList<>();
            for (TripExpenseSplit s : expenseSplits) {
                TripMember m = memberMap.get(s.getTripMemberId());
                User u = (m != null && m.getUserId() != null) ? userMap.get(m.getUserId()) : null;
                splitResponses.add(new TripExpenseSplitResponse(
                        s.getId(),
                        s.getTripExpenseId(),
                        s.getTripMemberId(),
                        m != null ? m.getDisplayName() : "Member #" + s.getTripMemberId(),
                        u != null ? u.getPictureUrl() : null,
                        s.getShareAmount()
                ));
            }

            result.add(new TripExpenseResponse(
                    e.getId(),
                    e.getTripId(),
                    e.getPaidByMemberId(),
                    payer != null ? payer.getDisplayName() : "Member #" + e.getPaidByMemberId(),
                    payerUser != null ? payerUser.getPictureUrl() : null,
                    e.getCreatedByUserId(),
                    creatorUser != null ? creatorUser.getName() : "User #" + e.getCreatedByUserId(),
                    e.getTitle(),
                    e.getAmount(),
                    e.getCategoryId(),
                    category != null ? category.getName() : "Uncategorized",
                    e.getNote(),
                    e.getExpenseDate(),
                    e.getSplitType(),
                    e.getCreatedAt(),
                    e.getUpdatedAt(),
                    canEdit,
                    canDelete,
                    splitResponses
            ));
        }

        return result;
    }
}
