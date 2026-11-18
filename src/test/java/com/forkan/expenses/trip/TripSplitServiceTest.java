package com.forkan.expenses.trip;

import com.forkan.expenses.trip.dto.ExpenseSplitItem;
import com.forkan.expenses.trip.entity.TripExpenseSplit;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.SplitType;
import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import com.forkan.expenses.trip.exception.TripValidationException;
import com.forkan.expenses.trip.service.TripSplitService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TripSplitServiceTest {

    private TripSplitService splitService;
    private List<TripMember> members;

    @BeforeEach
    void setUp() {
        splitService = new TripSplitService();

        // 4 members: Rahim(1), Karim(2), Jamal(3), Hasan(4)
        TripMember rahim = new TripMember(10L, 101L, "Rahim", "rahim@example.com", new BigDecimal("5000.00"), TripMemberRole.OWNER, TripMemberStatus.ACTIVE);
        setField(rahim, "id", 1L);

        TripMember karim = new TripMember(10L, 102L, "Karim", "karim@example.com", new BigDecimal("3000.00"), TripMemberRole.MEMBER, TripMemberStatus.ACTIVE);
        setField(karim, "id", 2L);

        TripMember jamal = new TripMember(10L, 103L, "Jamal", "jamal@example.com", null, TripMemberRole.MEMBER, TripMemberStatus.ACTIVE);
        setField(jamal, "id", 3L);

        TripMember hasan = new TripMember(10L, 104L, "Hasan", "hasan@example.com", new BigDecimal("4000.00"), TripMemberRole.MEMBER, TripMemberStatus.ACTIVE);
        setField(hasan, "id", 4L);

        members = List.of(rahim, karim, jamal, hasan);
    }

    private void setField(Object target, String fieldName, Object value) {
        try {
            var field = target.getClass().getDeclaredField(fieldName);
            field.setAccessible(true);
            field.set(target, value);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Test
    @DisplayName("Scenario A: Equal split shared by all four members (1200 / 4 = 300 each)")
    void testEqualSplitAllFourMembers() {
        BigDecimal total = new BigDecimal("1200.00");
        List<Long> participants = List.of(1L, 2L, 3L, 4L);

        List<TripExpenseSplit> splits = splitService.calculateSplits(100L, total, SplitType.EQUAL, participants, null, members);

        assertEquals(4, splits.size());
        for (TripExpenseSplit split : splits) {
            assertEquals(new BigDecimal("300.00"), split.getShareAmount());
        }

        BigDecimal sum = splits.stream().map(TripExpenseSplit::getShareAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(total, sum);
    }

    @Test
    @DisplayName("Scenario B: Equal split shared by only two members (1200 / 2 = 600 each)")
    void testEqualSplitTwoMembers() {
        BigDecimal total = new BigDecimal("1200.00");
        List<Long> participants = List.of(1L, 2L);

        List<TripExpenseSplit> splits = splitService.calculateSplits(100L, total, SplitType.EQUAL, participants, null, members);

        assertEquals(2, splits.size());
        assertEquals(1L, splits.get(0).getTripMemberId());
        assertEquals(new BigDecimal("600.00"), splits.get(0).getShareAmount());

        assertEquals(2L, splits.get(1).getTripMemberId());
        assertEquals(new BigDecimal("600.00"), splits.get(1).getShareAmount());

        BigDecimal sum = splits.stream().map(TripExpenseSplit::getShareAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(total, sum);
    }

    @Test
    @DisplayName("Scenario C: Equal split shared by three members (1200 / 3 = 400 each)")
    void testEqualSplitThreeMembers() {
        BigDecimal total = new BigDecimal("1200.00");
        List<Long> participants = List.of(1L, 2L, 3L);

        List<TripExpenseSplit> splits = splitService.calculateSplits(100L, total, SplitType.EQUAL, participants, null, members);

        assertEquals(3, splits.size());
        for (TripExpenseSplit split : splits) {
            assertEquals(new BigDecimal("400.00"), split.getShareAmount());
        }
    }

    @Test
    @DisplayName("Scenario D: Equal split shared by only one member (1200 / 1 = 1200)")
    void testEqualSplitSingleMember() {
        BigDecimal total = new BigDecimal("1200.00");
        List<Long> participants = List.of(3L); // Jamal only

        List<TripExpenseSplit> splits = splitService.calculateSplits(100L, total, SplitType.EQUAL, participants, null, members);

        assertEquals(1, splits.size());
        assertEquals(3L, splits.get(0).getTripMemberId());
        assertEquals(new BigDecimal("1200.00"), splits.get(0).getShareAmount());
    }

    @Test
    @DisplayName("Equal split with penny remainder distribution (100.00 / 3 = 33.34, 33.33, 33.33)")
    void testEqualSplitPennyRemainder() {
        BigDecimal total = new BigDecimal("100.00");
        List<Long> participants = List.of(1L, 2L, 3L);

        List<TripExpenseSplit> splits = splitService.calculateSplits(100L, total, SplitType.EQUAL, participants, null, members);

        assertEquals(3, splits.size());
        assertEquals(new BigDecimal("33.34"), splits.get(0).getShareAmount());
        assertEquals(new BigDecimal("33.33"), splits.get(1).getShareAmount());
        assertEquals(new BigDecimal("33.33"), splits.get(2).getShareAmount());

        BigDecimal sum = splits.stream().map(TripExpenseSplit::getShareAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(total, sum);
    }

    @Test
    @DisplayName("Custom amount split with valid sum (1500 + 1000 + 500 = 3000)")
    void testCustomAmountSplitSuccess() {
        BigDecimal total = new BigDecimal("3000.00");
        List<Long> participants = List.of(1L, 2L, 3L);
        List<ExpenseSplitItem> customSplits = List.of(
                new ExpenseSplitItem(1L, new BigDecimal("1500.00")),
                new ExpenseSplitItem(2L, new BigDecimal("1000.00")),
                new ExpenseSplitItem(3L, new BigDecimal("500.00"))
        );

        List<TripExpenseSplit> splits = splitService.calculateSplits(100L, total, SplitType.CUSTOM_AMOUNT, participants, customSplits, members);

        assertEquals(3, splits.size());
        assertEquals(new BigDecimal("1500.00"), splits.get(0).getShareAmount());
        assertEquals(new BigDecimal("1000.00"), splits.get(1).getShareAmount());
        assertEquals(new BigDecimal("500.00"), splits.get(2).getShareAmount());

        BigDecimal sum = splits.stream().map(TripExpenseSplit::getShareAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        assertEquals(total, sum);
    }

    @Test
    @DisplayName("Custom amount split fails when sum does not match total amount")
    void testCustomAmountSplitSumMismatch() {
        BigDecimal total = new BigDecimal("3000.00");
        List<Long> participants = List.of(1L, 2L, 3L);
        List<ExpenseSplitItem> customSplits = List.of(
                new ExpenseSplitItem(1L, new BigDecimal("1500.00")),
                new ExpenseSplitItem(2L, new BigDecimal("1000.00")),
                new ExpenseSplitItem(3L, new BigDecimal("400.00")) // Sum = 2900 != 3000
        );

        TripValidationException ex = assertThrows(TripValidationException.class, () ->
                splitService.calculateSplits(100L, total, SplitType.CUSTOM_AMOUNT, participants, customSplits, members)
        );
        assertTrue(ex.getMessage().contains("does not match"));
    }

    @Test
    @DisplayName("Reject empty participant selection")
    void testRejectEmptyParticipants() {
        BigDecimal total = new BigDecimal("1000.00");

        assertThrows(TripValidationException.class, () ->
                splitService.calculateSplits(100L, total, SplitType.EQUAL, List.of(), null, members)
        );
    }

    @Test
    @DisplayName("Reject participant not in trip")
    void testRejectInvalidParticipant() {
        BigDecimal total = new BigDecimal("1000.00");
        List<Long> participants = List.of(1L, 999L); // 999 not in members

        TripValidationException ex = assertThrows(TripValidationException.class, () ->
                splitService.calculateSplits(100L, total, SplitType.EQUAL, participants, null, members)
        );
        assertTrue(ex.getMessage().contains("not an active member"));
    }
}
