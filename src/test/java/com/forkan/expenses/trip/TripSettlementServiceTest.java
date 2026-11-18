package com.forkan.expenses.trip;

import com.forkan.expenses.trip.dto.MemberSettlementBalance;
import com.forkan.expenses.trip.dto.SettlementRecommendation;
import com.forkan.expenses.trip.dto.TripSettlementPaymentRequest;
import com.forkan.expenses.trip.dto.TripSettlementPaymentResponse;
import com.forkan.expenses.trip.dto.TripSettlementSummaryResponse;
import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripCategory;
import com.forkan.expenses.trip.entity.TripExpense;
import com.forkan.expenses.trip.entity.TripExpenseSplit;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.SettlementStatus;
import com.forkan.expenses.trip.enums.SplitType;
import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import com.forkan.expenses.trip.exception.TripValidationException;
import com.forkan.expenses.trip.repository.TripCategoryRepository;
import com.forkan.expenses.trip.repository.TripExpenseRepository;
import com.forkan.expenses.trip.repository.TripExpenseSplitRepository;
import com.forkan.expenses.trip.repository.TripMemberRepository;
import com.forkan.expenses.trip.repository.TripRepository;
import com.forkan.expenses.trip.repository.TripSettlementPaymentRepository;
import com.forkan.expenses.trip.service.TripSecurityService;
import com.forkan.expenses.trip.service.TripSettlementService;
import com.forkan.expenses.user.User;
import com.forkan.expenses.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:settlement-tests;DB_CLOSE_DELAY=-1"
})
class TripSettlementServiceTest {

    @Autowired
    private TripSettlementService settlementService;

    @Autowired
    private TripRepository tripRepository;

    @Autowired
    private TripMemberRepository memberRepository;

    @Autowired
    private TripCategoryRepository categoryRepository;

    @Autowired
    private TripExpenseRepository expenseRepository;

    @Autowired
    private TripExpenseSplitRepository splitRepository;

    @Autowired
    private TripSettlementPaymentRepository paymentRepository;

    @Autowired
    private UserRepository userRepository;

    private Long tripId;
    private TripMember rahim;
    private TripMember karim;
    private TripMember jamal;
    private TripMember hasan;
    private Long ownerUserId;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        splitRepository.deleteAll();
        expenseRepository.deleteAll();
        categoryRepository.deleteAll();
        memberRepository.deleteAll();
        tripRepository.deleteAll();
        userRepository.deleteAll();

        // Create Users
        User u1 = userRepository.save(new User("sub-rahim", "rahim@example.com", "Rahim", null, true));
        User u2 = userRepository.save(new User("sub-karim", "karim@example.com", "Karim", null, true));
        User u3 = userRepository.save(new User("sub-jamal", "jamal@example.com", "Jamal", null, true));
        User u4 = userRepository.save(new User("sub-hasan", "hasan@example.com", "Hasan", null, true));
        ownerUserId = u1.getId();

        // Create Trip
        Trip trip = tripRepository.save(new Trip("Sylhet Tour", "Annual outing", "Sylhet",
                LocalDate.now(), LocalDate.now().plusDays(3), ownerUserId, "BDT"));
        tripId = trip.getId();

        // Create Members
        rahim = memberRepository.save(new TripMember(tripId, u1.getId(), "Rahim", u1.getEmail(), new BigDecimal("6000.00"), TripMemberRole.OWNER, TripMemberStatus.ACTIVE));
        karim = memberRepository.save(new TripMember(tripId, u2.getId(), "Karim", u2.getEmail(), new BigDecimal("4000.00"), TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));
        jamal = memberRepository.save(new TripMember(tripId, u3.getId(), "Jamal", u3.getEmail(), null, TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));
        hasan = memberRepository.save(new TripMember(tripId, u4.getId(), "Hasan", u4.getEmail(), new BigDecimal("4000.00"), TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));

        TripCategory food = categoryRepository.save(new TripCategory(tripId, "Food"));

        // Setup the exact scenario from Section 10:
        // Rahim paid ৳6,000
        // Karim paid ৳4,000
        // Jamal paid ৳2,000
        // Hasan paid ৳0
        // Each has total share ৳3,000 (total = ৳12,000)
        createExpenseWithFourWaySplit(rahim.getId(), new BigDecimal("6000.00"), food.getId());
        createExpenseWithFourWaySplit(karim.getId(), new BigDecimal("4000.00"), food.getId());
        createExpenseWithFourWaySplit(jamal.getId(), new BigDecimal("2000.00"), food.getId());
    }

    private void createExpenseWithFourWaySplit(Long paidByMemberId, BigDecimal amount, Long categoryId) {
        TripExpense exp = expenseRepository.save(new TripExpense(
                tripId, paidByMemberId, ownerUserId, "Group Food", amount, categoryId, "Remarks", LocalDate.now(), SplitType.EQUAL
        ));

        BigDecimal share = amount.divide(new BigDecimal("4"), 2, java.math.RoundingMode.HALF_UP);
        splitRepository.save(new TripExpenseSplit(exp.getId(), rahim.getId(), share));
        splitRepository.save(new TripExpenseSplit(exp.getId(), karim.getId(), share));
        splitRepository.save(new TripExpenseSplit(exp.getId(), jamal.getId(), share));
        splitRepository.save(new TripExpenseSplit(exp.getId(), hasan.getId(), share));
    }

    @Test
    @DisplayName("Verify balances and recommended transfers match Section 10 requirements exactly")
    void testSettlementEngineSection10Example() {
        TripSettlementSummaryResponse summary = settlementService.getSettlementSummary(tripId, ownerUserId);

        assertEquals(SettlementStatus.OUTSTANDING, summary.status());
        assertEquals(new BigDecimal("12000.00"), summary.totalExpenses());
        assertEquals(new BigDecimal("0.00"), summary.totalSettlementPayments());

        // Check individual balances
        List<MemberSettlementBalance> balances = summary.balances();
        assertEquals(4, balances.size());

        MemberSettlementBalance rahimBal = balances.stream().filter(b -> b.memberId().equals(rahim.getId())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("6000.00"), rahimBal.totalPaid());
        assertEquals(new BigDecimal("3000.00"), rahimBal.totalShare());
        assertEquals(new BigDecimal("3000.00"), rahimBal.currentNetBalance()); // +3000

        MemberSettlementBalance karimBal = balances.stream().filter(b -> b.memberId().equals(karim.getId())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("4000.00"), karimBal.totalPaid());
        assertEquals(new BigDecimal("3000.00"), karimBal.totalShare());
        assertEquals(new BigDecimal("1000.00"), karimBal.currentNetBalance()); // +1000

        MemberSettlementBalance jamalBal = balances.stream().filter(b -> b.memberId().equals(jamal.getId())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("2000.00"), jamalBal.totalPaid());
        assertEquals(new BigDecimal("3000.00"), jamalBal.totalShare());
        assertEquals(new BigDecimal("-1000.00"), jamalBal.currentNetBalance()); // -1000

        MemberSettlementBalance hasanBal = balances.stream().filter(b -> b.memberId().equals(hasan.getId())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("0.00"), hasanBal.totalPaid());
        assertEquals(new BigDecimal("3000.00"), hasanBal.totalShare());
        assertEquals(new BigDecimal("-3000.00"), hasanBal.currentNetBalance()); // -3000

        // Verify net balances sum to exactly zero
        BigDecimal sumNet = balances.stream().map(MemberSettlementBalance::currentNetBalance).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(0, sumNet.compareTo(BigDecimal.ZERO));

        // Verify settlement recommendations
        List<SettlementRecommendation> recommendations = summary.recommendedSettlements();
        assertNotNull(recommendations);
        assertTrue(recommendations.size() <= 3, "Greedy algorithm should settle in at most N-1 transactions");

        BigDecimal totalRecommended = recommendations.stream().map(SettlementRecommendation::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(new BigDecimal("4000.00"), totalRecommended);

        for (SettlementRecommendation rec : recommendations) {
            assertTrue(rec.amount().compareTo(BigDecimal.ZERO) > 0, "No zero or negative transfer recommendations");
        }
    }

    @Test
    @DisplayName("Record partial and full settlement payment flow")
    void testRecordPartialAndFullSettlement() {
        // Hasan owes 3000. Hasan pays Rahim 2000 (partial)
        TripSettlementPaymentRequest partialPayment = new TripSettlementPaymentRequest(
                hasan.getId(), rahim.getId(), new BigDecimal("2000.00"), LocalDate.now(), "Partial transfer"
        );
        TripSettlementPaymentResponse paymentResponse = settlementService.recordPayment(tripId, partialPayment, ownerUserId);
        assertNotNull(paymentResponse.id());
        assertEquals(new BigDecimal("2000.00"), paymentResponse.amount());

        // Check updated summary -> PARTIALLY_SETTLED
        TripSettlementSummaryResponse summary1 = settlementService.getSettlementSummary(tripId, ownerUserId);
        assertEquals(SettlementStatus.PARTIALLY_SETTLED, summary1.status());

        MemberSettlementBalance hasanBal1 = summary1.balances().stream().filter(b -> b.memberId().equals(hasan.getId())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("-1000.00"), hasanBal1.currentNetBalance()); // was -3000, now -1000
        assertEquals("PARTIALLY_SETTLED", hasanBal1.settlementStatus());

        MemberSettlementBalance rahimBal1 = summary1.balances().stream().filter(b -> b.memberId().equals(rahim.getId())).findFirst().orElseThrow();
        assertEquals(new BigDecimal("1000.00"), rahimBal1.currentNetBalance()); // was +3000, now +1000

        // Hasan pays Karim 1000
        settlementService.recordPayment(tripId, new TripSettlementPaymentRequest(
                hasan.getId(), karim.getId(), new BigDecimal("1000.00"), LocalDate.now(), "Hasan final"
        ), ownerUserId);

        // Jamal pays Rahim 1000
        settlementService.recordPayment(tripId, new TripSettlementPaymentRequest(
                jamal.getId(), rahim.getId(), new BigDecimal("1000.00"), LocalDate.now(), "Jamal final"
        ), ownerUserId);

        // Check updated summary -> SETTLED
        TripSettlementSummaryResponse summary2 = settlementService.getSettlementSummary(tripId, ownerUserId);
        assertEquals(SettlementStatus.SETTLED, summary2.status());
        assertEquals(0, summary2.recommendedSettlements().size());

        for (MemberSettlementBalance b : summary2.balances()) {
            assertEquals(new BigDecimal("0.00"), b.currentNetBalance());
            assertEquals("SETTLED", b.settlementStatus());
        }
    }

    @Test
    @DisplayName("Prevent payer and receiver being the same member")
    void testPreventPayingSelf() {
        TripSettlementPaymentRequest selfPay = new TripSettlementPaymentRequest(
                rahim.getId(), rahim.getId(), new BigDecimal("100.00"), LocalDate.now(), "Self payment"
        );

        assertThrows(TripValidationException.class, () ->
                settlementService.recordPayment(tripId, selfPay, ownerUserId)
        );
    }
}
