package com.forkan.expenses.trip.service;

import com.forkan.expenses.trip.dto.CategoryBreakdownItem;
import com.forkan.expenses.trip.dto.DailySpendingItem;
import com.forkan.expenses.trip.dto.MemberSpendingItem;
import com.forkan.expenses.trip.dto.TripExpenseResponse;
import com.forkan.expenses.trip.dto.TripMemberResponse;
import com.forkan.expenses.trip.dto.TripSettlementSummaryResponse;
import com.forkan.expenses.trip.dto.TripSummaryResponse;
import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripCategory;
import com.forkan.expenses.trip.entity.TripExpense;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.SettlementStatus;
import com.forkan.expenses.trip.enums.TripStatus;
import com.forkan.expenses.trip.repository.TripCategoryRepository;
import com.forkan.expenses.trip.repository.TripExpenseRepository;
import com.forkan.expenses.trip.repository.TripMemberRepository;
import com.forkan.expenses.trip.repository.TripRepository;
import com.forkan.expenses.trip.repository.TripSettlementPaymentRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class TripSummaryService {

    private static final BigDecimal ZERO = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

    private final TripSecurityService securityService;
    private final TripRepository tripRepository;
    private final TripMemberRepository memberRepository;
    private final TripExpenseRepository expenseRepository;
    private final TripCategoryRepository categoryRepository;
    private final TripSettlementPaymentRepository paymentRepository;
    private final TripMemberService memberService;
    private final TripExpenseService expenseService;
    private final TripSettlementService settlementService;

    public TripSummaryService(TripSecurityService securityService,
                              TripRepository tripRepository,
                              TripMemberRepository memberRepository,
                              TripExpenseRepository expenseRepository,
                              TripCategoryRepository categoryRepository,
                              TripSettlementPaymentRepository paymentRepository,
                              TripMemberService memberService,
                              TripExpenseService expenseService,
                              TripSettlementService settlementService) {
        this.securityService = securityService;
        this.tripRepository = tripRepository;
        this.memberRepository = memberRepository;
        this.expenseRepository = expenseRepository;
        this.categoryRepository = categoryRepository;
        this.paymentRepository = paymentRepository;
        this.memberService = memberService;
        this.expenseService = expenseService;
        this.settlementService = settlementService;
    }

    @Transactional
    public TripSummaryResponse getTripSummary(Long tripId, Long currentUserId) {
        securityService.requireActiveMember(tripId, currentUserId);
        Trip trip = securityService.getTripOrThrow(tripId);

        List<TripMemberResponse> memberResponses = memberService.getMembers(tripId, currentUserId);
        List<TripExpense> expenses = expenseRepository.findByTripIdOrderByExpenseDateDescCreatedAtDesc(tripId);
        List<TripCategory> categories = categoryRepository.findByTripIdOrderByNameAsc(tripId);
        Map<Long, TripCategory> categoryMap = categories.stream().collect(Collectors.toMap(TripCategory::getId, Function.identity()));

        BigDecimal totalExpenseAmount = expenseRepository.sumAmountByTripId(tripId) != null
                ? expenseRepository.sumAmountByTripId(tripId).setScale(2, RoundingMode.HALF_UP)
                : ZERO;
        long totalExpenseCount = expenses.size();
        BigDecimal totalSettlementPayments = paymentRepository.sumAmountByTripId(tripId) != null
                ? paymentRepository.sumAmountByTripId(tripId).setScale(2, RoundingMode.HALF_UP)
                : ZERO;

        // Category breakdown
        Map<Long, List<TripExpense>> expensesByCategory = expenses.stream().collect(Collectors.groupingBy(TripExpense::getCategoryId));
        List<CategoryBreakdownItem> categoryBreakdown = new ArrayList<>();

        for (Map.Entry<Long, List<TripExpense>> entry : expensesByCategory.entrySet()) {
            Long catId = entry.getKey();
            List<TripExpense> catExpenses = entry.getValue();
            BigDecimal catSum = catExpenses.stream().map(TripExpense::getAmount).reduce(ZERO, BigDecimal::add);
            double pct = totalExpenseAmount.compareTo(ZERO) > 0
                    ? catSum.divide(totalExpenseAmount, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue()
                    : 0.0;
            TripCategory cat = categoryMap.get(catId);
            categoryBreakdown.add(new CategoryBreakdownItem(
                    catId,
                    cat != null ? cat.getName() : "Uncategorized",
                    catSum,
                    pct,
                    catExpenses.size()
            ));
        }
        categoryBreakdown.sort(Comparator.comparing(CategoryBreakdownItem::totalAmount).reversed());

        // Member spending breakdown
        List<MemberSpendingItem> memberSpending = new ArrayList<>();
        for (TripMemberResponse m : memberResponses) {
            BigDecimal paid = m.totalPaid() != null ? m.totalPaid() : ZERO;
            double pct = totalExpenseAmount.compareTo(ZERO) > 0
                    ? paid.divide(totalExpenseAmount, 4, RoundingMode.HALF_UP).multiply(BigDecimal.valueOf(100)).doubleValue()
                    : 0.0;
            memberSpending.add(new MemberSpendingItem(
                    m.id(),
                    m.displayName(),
                    m.pictureUrl(),
                    paid,
                    pct
            ));
        }
        memberSpending.sort(Comparator.comparing(MemberSpendingItem::totalPaid).reversed());

        // Spending timeline
        Map<LocalDate, List<TripExpense>> expensesByDate = new TreeMap<>(Comparator.naturalOrder());
        for (TripExpense exp : expenses) {
            expensesByDate.computeIfAbsent(exp.getExpenseDate(), k -> new ArrayList<>()).add(exp);
        }

        List<DailySpendingItem> timeline = new ArrayList<>();
        for (Map.Entry<LocalDate, List<TripExpense>> entry : expensesByDate.entrySet()) {
            BigDecimal daySum = entry.getValue().stream().map(TripExpense::getAmount).reduce(ZERO, BigDecimal::add);
            timeline.add(new DailySpendingItem(entry.getKey(), daySum, entry.getValue().size()));
        }

        // Recent expenses (up to 10)
        List<TripExpenseResponse> recentExpenses = expenseService.getExpenses(tripId, null, null, null, null, currentUserId)
                .stream().limit(10).toList();

        // Settlement summary
        TripSettlementSummaryResponse settlementSummary = settlementService.getSettlementSummary(tripId, currentUserId);

        TripStatus currentStatus = trip.getStatus();
        if (settlementSummary.status() == SettlementStatus.SETTLED
                && totalExpenseCount > 0
                && currentStatus == TripStatus.ACTIVE) {
            trip.markCompleted();
            tripRepository.save(trip);
            currentStatus = TripStatus.COMPLETED;
        }

        return new TripSummaryResponse(
                tripId,
                trip.getName(),
                trip.getDescription(),
                trip.getDestination(),
                trip.getStartDate(),
                trip.getEndDate(),
                trip.getCurrencyCode(),
                currentStatus,
                memberResponses.size(),
                totalExpenseAmount,
                totalExpenseCount,
                totalSettlementPayments,
                memberResponses,
                categoryBreakdown,
                memberSpending,
                timeline,
                recentExpenses,
                settlementSummary
        );
    }
}
