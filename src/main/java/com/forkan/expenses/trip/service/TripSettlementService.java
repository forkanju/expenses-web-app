package com.forkan.expenses.trip.service;

import com.forkan.expenses.trip.dto.MemberSettlementBalance;
import com.forkan.expenses.trip.dto.SettlementRecommendation;
import com.forkan.expenses.trip.dto.TripSettlementPaymentRequest;
import com.forkan.expenses.trip.dto.TripSettlementPaymentResponse;
import com.forkan.expenses.trip.dto.TripSettlementSummaryResponse;
import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripExpense;
import com.forkan.expenses.trip.entity.TripExpenseSplit;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.entity.TripSettlementPayment;
import com.forkan.expenses.trip.enums.SettlementStatus;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import com.forkan.expenses.trip.enums.TripStatus;
import com.forkan.expenses.trip.exception.TripMemberNotFoundException;
import com.forkan.expenses.trip.exception.TripValidationException;
import com.forkan.expenses.trip.repository.TripExpenseRepository;
import com.forkan.expenses.trip.repository.TripExpenseSplitRepository;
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
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TripSettlementService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final TripSecurityService securityService;
    private final TripRepository tripRepository;
    private final TripMemberRepository memberRepository;
    private final TripExpenseRepository expenseRepository;
    private final TripExpenseSplitRepository splitRepository;
    private final TripSettlementPaymentRepository paymentRepository;
    private final UserRepository userRepository;

    public TripSettlementService(TripSecurityService securityService,
                                 TripRepository tripRepository,
                                 TripMemberRepository memberRepository,
                                 TripExpenseRepository expenseRepository,
                                 TripExpenseSplitRepository splitRepository,
                                 TripSettlementPaymentRepository paymentRepository,
                                 UserRepository userRepository) {
        this.securityService = securityService;
        this.tripRepository = tripRepository;
        this.memberRepository = memberRepository;
        this.expenseRepository = expenseRepository;
        this.splitRepository = splitRepository;
        this.paymentRepository = paymentRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public TripSettlementSummaryResponse getSettlementSummary(Long tripId, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        List<TripMember> members = memberRepository.findByTripIdOrderByCreatedAtAsc(tripId).stream()
                .filter(m -> m.getStatus() == TripMemberStatus.ACTIVE)
                .toList();
        List<TripExpense> expenses = expenseRepository.findByTripIdOrderByExpenseDateDescCreatedAtDesc(tripId);
        List<Long> expenseIds = expenses.stream().map(TripExpense::getId).toList();
        List<TripExpenseSplit> splits = expenseIds.isEmpty() ? List.of() : splitRepository.findByTripExpenseIdIn(expenseIds);
        List<TripSettlementPayment> payments = paymentRepository.findByTripIdOrderByPaymentDateDescCreatedAtDesc(tripId);

        // Fetch users map for profile pictures
        Set<Long> userIds = members.stream()
                .map(TripMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userRepository.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, Function.identity()));

        // Aggregate amounts
        Map<Long, BigDecimal> paidByMember = new HashMap<>();
        for (TripExpense exp : expenses) {
            paidByMember.merge(exp.getPaidByMemberId(), exp.getAmount(), BigDecimal::add);
        }

        Map<Long, BigDecimal> shareByMember = new HashMap<>();
        for (TripExpenseSplit split : splits) {
            shareByMember.merge(split.getTripMemberId(), split.getShareAmount(), BigDecimal::add);
        }

        Map<Long, BigDecimal> paymentsMadeMap = new HashMap<>();
        Map<Long, BigDecimal> paymentsReceivedMap = new HashMap<>();
        for (TripSettlementPayment p : payments) {
            paymentsMadeMap.merge(p.getPayerMemberId(), p.getAmount(), BigDecimal::add);
            paymentsReceivedMap.merge(p.getReceiverMemberId(), p.getAmount(), BigDecimal::add);
        }

        List<MemberSettlementBalance> balances = new ArrayList<>();
        Map<Long, TripMember> memberMap = members.stream().collect(Collectors.toMap(TripMember::getId, Function.identity()));

        for (TripMember member : members) {
            BigDecimal paid = paidByMember.getOrDefault(member.getId(), ZERO).setScale(2, RoundingMode.HALF_UP);
            BigDecimal share = shareByMember.getOrDefault(member.getId(), ZERO).setScale(2, RoundingMode.HALF_UP);
            BigDecimal originalNet = paid.subtract(share).setScale(2, RoundingMode.HALF_UP);

            BigDecimal pMade = paymentsMadeMap.getOrDefault(member.getId(), ZERO).setScale(2, RoundingMode.HALF_UP);
            BigDecimal pRecv = paymentsReceivedMap.getOrDefault(member.getId(), ZERO).setScale(2, RoundingMode.HALF_UP);

            BigDecimal currentNet = originalNet.add(pMade).subtract(pRecv).setScale(2, RoundingMode.HALF_UP);

            String statusStr;
            if (currentNet.compareTo(ZERO) == 0) {
                statusStr = "SETTLED";
            } else if (pMade.compareTo(ZERO) > 0 || pRecv.compareTo(ZERO) > 0) {
                statusStr = "PARTIALLY_SETTLED";
            } else {
                statusStr = "OUTSTANDING";
            }

            User user = member.getUserId() != null ? userMap.get(member.getUserId()) : null;
            String pictureUrl = user != null ? user.getPictureUrl() : null;

            balances.add(new MemberSettlementBalance(
                    member.getId(),
                    member.getDisplayName(),
                    pictureUrl,
                    member.getRole(),
                    member.getTargetBudget(),
                    paid,
                    share,
                    originalNet,
                    pMade,
                    pRecv,
                    currentNet,
                    statusStr
            ));
        }

        // Generate greedy debt settlement recommendations from currentNet balances
        List<SettlementRecommendation> recommendations = calculateSettlementRecommendations(balances, memberMap, userMap);

        // Overall status
        boolean allSettled = balances.stream().allMatch(b -> b.currentNetBalance().compareTo(ZERO) == 0);
        BigDecimal totalPayments = paymentRepository.sumAmountByTripId(tripId) != null
                ? paymentRepository.sumAmountByTripId(tripId).setScale(2, RoundingMode.HALF_UP)
                : ZERO;
        BigDecimal totalExpenses = expenseRepository.sumAmountByTripId(tripId) != null
                ? expenseRepository.sumAmountByTripId(tripId).setScale(2, RoundingMode.HALF_UP)
                : ZERO;

        SettlementStatus overallStatus;
        if (allSettled) {
            overallStatus = SettlementStatus.SETTLED;
        } else if (totalPayments.compareTo(ZERO) > 0) {
            overallStatus = SettlementStatus.PARTIALLY_SETTLED;
        } else {
            overallStatus = SettlementStatus.OUTSTANDING;
        }

        List<TripSettlementPaymentResponse> paymentsHistory = payments.stream()
                .map(p -> toPaymentResponse(p, memberMap, userMap))
                .toList();

        return new TripSettlementSummaryResponse(
                tripId,
                overallStatus,
                trip.getCurrencyCode(),
                totalExpenses,
                totalPayments,
                balances,
                recommendations,
                paymentsHistory
        );
    }

    @Transactional
    public TripSettlementPaymentResponse recordPayment(Long tripId, TripSettlementPaymentRequest request, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        if (trip.isCompleted()) {
            throw new TripValidationException("Cannot record settlement payments for a completed trip");
        }

        if (request.amount() == null || request.amount().compareTo(ZERO) <= 0) {
            throw new TripValidationException("Settlement payment amount must be greater than zero");
        }

        if (Objects.equals(request.payerMemberId(), request.receiverMemberId())) {
            throw new TripValidationException("Payer and receiver cannot be the same member");
        }

        TripMember payer = memberRepository.findById(request.payerMemberId())
                .filter(m -> m.getTripId().equals(tripId))
                .orElseThrow(() -> new TripMemberNotFoundException("Payer member not found in this trip"));

        TripMember receiver = memberRepository.findById(request.receiverMemberId())
                .filter(m -> m.getTripId().equals(tripId))
                .orElseThrow(() -> new TripMemberNotFoundException("Receiver member not found in this trip"));

        TripSettlementPayment payment = new TripSettlementPayment(
                tripId,
                payer.getId(),
                receiver.getId(),
                request.amount().setScale(2, RoundingMode.HALF_UP),
                request.paymentDate(),
                request.note(),
                currentUserId
        );

        TripSettlementPayment saved = paymentRepository.save(payment);

        // Auto-complete trip if all member balances are settled
        TripSettlementSummaryResponse summaryAfterPayment = getSettlementSummary(tripId, currentUserId);
        if (summaryAfterPayment.status() == SettlementStatus.SETTLED && trip.getStatus() == TripStatus.ACTIVE) {
            trip.markCompleted();
            tripRepository.save(trip);
        }

        User payerUser = payer.getUserId() != null ? userRepository.findById(payer.getUserId()).orElse(null) : null;
        User receiverUser = receiver.getUserId() != null ? userRepository.findById(receiver.getUserId()).orElse(null) : null;

        return new TripSettlementPaymentResponse(
                saved.getId(),
                tripId,
                payer.getId(),
                payer.getDisplayName(),
                payerUser != null ? payerUser.getPictureUrl() : null,
                receiver.getId(),
                receiver.getDisplayName(),
                receiverUser != null ? receiverUser.getPictureUrl() : null,
                saved.getAmount(),
                saved.getPaymentDate(),
                saved.getNote(),
                saved.getRecordedByUserId(),
                saved.getCreatedAt()
        );
    }

    @Transactional(readOnly = true)
    public List<TripSettlementPaymentResponse> getPaymentsHistory(Long tripId, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);

        List<TripMember> members = memberRepository.findByTripIdOrderByCreatedAtAsc(tripId).stream()
                .filter(m -> m.getStatus() == TripMemberStatus.ACTIVE)
                .toList();
        Map<Long, TripMember> memberMap = members.stream().collect(Collectors.toMap(TripMember::getId, Function.identity()));

        Set<Long> userIds = members.stream()
                .map(TripMember::getUserId)
                .filter(Objects::nonNull)
                .collect(Collectors.toSet());
        Map<Long, User> userMap = userIds.isEmpty() ? Map.of() :
                userRepository.findAllById(userIds).stream().collect(Collectors.toMap(User::getId, Function.identity()));

        return paymentRepository.findByTripIdOrderByPaymentDateDescCreatedAtDesc(tripId).stream()
                .map(p -> toPaymentResponse(p, memberMap, userMap))
                .toList();
    }

    /**
     * Pure, deterministic greedy debt settlement recommendation algorithm.
     */
    private List<SettlementRecommendation> calculateSettlementRecommendations(List<MemberSettlementBalance> balances,
                                                                              Map<Long, TripMember> memberMap,
                                                                              Map<Long, User> userMap) {
        List<SettlementRecommendation> recommendations = new ArrayList<>();

        record Debtor(Long memberId, BigDecimal debt) {}
        record Creditor(Long memberId, BigDecimal credit) {}

        List<Debtor> debtors = new ArrayList<>();
        List<Creditor> creditors = new ArrayList<>();

        for (MemberSettlementBalance b : balances) {
            BigDecimal net = b.currentNetBalance();
            if (net.compareTo(ZERO) < 0) {
                debtors.add(new Debtor(b.memberId(), net.abs()));
            } else if (net.compareTo(ZERO) > 0) {
                creditors.add(new Creditor(b.memberId(), net));
            }
        }

        // Sort descending by magnitude to minimize transactions
        debtors.sort(Comparator.comparing(Debtor::debt).reversed());
        creditors.sort(Comparator.comparing(Creditor::credit).reversed());

        int dIdx = 0;
        int cIdx = 0;

        while (dIdx < debtors.size() && cIdx < creditors.size()) {
            Debtor d = debtors.get(dIdx);
            Creditor c = creditors.get(cIdx);

            BigDecimal transfer = d.debt.min(c.credit).setScale(2, RoundingMode.HALF_UP);
            if (transfer.compareTo(ZERO) > 0) {
                TripMember payerMember = memberMap.get(d.memberId);
                TripMember receiverMember = memberMap.get(c.memberId);

                User payerUser = (payerMember != null && payerMember.getUserId() != null) ? userMap.get(payerMember.getUserId()) : null;
                User receiverUser = (receiverMember != null && receiverMember.getUserId() != null) ? userMap.get(receiverMember.getUserId()) : null;

                recommendations.add(new SettlementRecommendation(
                        d.memberId,
                        payerMember != null ? payerMember.getDisplayName() : "Member #" + d.memberId,
                        payerUser != null ? payerUser.getPictureUrl() : null,
                        c.memberId,
                        receiverMember != null ? receiverMember.getDisplayName() : "Member #" + c.memberId,
                        receiverUser != null ? receiverUser.getPictureUrl() : null,
                        transfer
                ));
            }

            BigDecimal remainingDebt = d.debt.subtract(transfer);
            BigDecimal remainingCredit = c.credit.subtract(transfer);

            if (remainingDebt.compareTo(ZERO) <= 0) {
                dIdx++;
            } else {
                debtors.set(dIdx, new Debtor(d.memberId, remainingDebt));
            }

            if (remainingCredit.compareTo(ZERO) <= 0) {
                cIdx++;
            } else {
                creditors.set(cIdx, new Creditor(c.memberId, remainingCredit));
            }
        }

        return recommendations;
    }

    private TripSettlementPaymentResponse toPaymentResponse(TripSettlementPayment p,
                                                            Map<Long, TripMember> memberMap,
                                                            Map<Long, User> userMap) {
        TripMember payer = memberMap.get(p.getPayerMemberId());
        TripMember receiver = memberMap.get(p.getReceiverMemberId());

        User payerUser = (payer != null && payer.getUserId() != null) ? userMap.get(payer.getUserId()) : null;
        User receiverUser = (receiver != null && receiver.getUserId() != null) ? userMap.get(receiver.getUserId()) : null;

        return new TripSettlementPaymentResponse(
                p.getId(),
                p.getTripId(),
                p.getPayerMemberId(),
                payer != null ? payer.getDisplayName() : "Member #" + p.getPayerMemberId(),
                payerUser != null ? payerUser.getPictureUrl() : null,
                p.getReceiverMemberId(),
                receiver != null ? receiver.getDisplayName() : "Member #" + p.getReceiverMemberId(),
                receiverUser != null ? receiverUser.getPictureUrl() : null,
                p.getAmount(),
                p.getPaymentDate(),
                p.getNote(),
                p.getRecordedByUserId(),
                p.getCreatedAt()
        );
    }
}
