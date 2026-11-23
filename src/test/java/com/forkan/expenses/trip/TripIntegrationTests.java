package com.forkan.expenses.trip;

import com.forkan.expenses.trip.entity.Trip;
import com.forkan.expenses.trip.entity.TripCategory;
import com.forkan.expenses.trip.entity.TripExpense;
import com.forkan.expenses.trip.entity.TripExpenseSplit;
import com.forkan.expenses.trip.entity.TripMember;
import com.forkan.expenses.trip.enums.SplitType;
import com.forkan.expenses.trip.enums.TripMemberRole;
import com.forkan.expenses.trip.enums.TripMemberStatus;
import com.forkan.expenses.trip.enums.TripStatus;
import com.forkan.expenses.trip.repository.TripCategoryRepository;
import com.forkan.expenses.trip.repository.TripExpenseRepository;
import com.forkan.expenses.trip.repository.TripExpenseSplitRepository;
import com.forkan.expenses.trip.repository.TripMemberRepository;
import com.forkan.expenses.trip.repository.TripRepository;
import com.forkan.expenses.trip.repository.TripSettlementPaymentRepository;
import com.forkan.expenses.user.User;
import com.forkan.expenses.user.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:trip-integration-tests;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class TripIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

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

    private User alice;
    private User bob;
    private User charlie;
    private User outsider;

    @BeforeEach
    void setUp() {
        paymentRepository.deleteAll();
        splitRepository.deleteAll();
        expenseRepository.deleteAll();
        categoryRepository.deleteAll();
        memberRepository.deleteAll();
        tripRepository.deleteAll();
        userRepository.deleteAll();

        alice = userRepository.save(new User("sub-alice", "alice@example.com", "Alice", null, true));
        bob = userRepository.save(new User("sub-bob", "bob@example.com", "Bob", null, true));
        charlie = userRepository.save(new User("sub-charlie", "charlie@example.com", "Charlie", null, true));
        outsider = userRepository.save(new User("sub-outsider", "outsider@example.com", "Outsider", null, true));
    }

    @Test
    @DisplayName("Complete Trip Lifecycle: Create, Add Members, Categories, Flexible Expense Sharing, Settlements")
    void testCompleteTripLifecycle() throws Exception {
        // 1. Alice creates a Trip
        String createJson = """
                {
                    "name": "Cox's Bazar Tour",
                    "description": "Beach weekend with friends",
                    "destination": "Cox's Bazar",
                    "startDate": "2026-11-20",
                    "endDate": "2026-11-24",
                    "currencyCode": "BDT"
                }
                """;

        mockMvc.perform(post("/api/trips")
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(createJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Cox's Bazar Tour"))
                .andExpect(jsonPath("$.isOwner").value(true))
                .andExpect(jsonPath("$.memberCount").value(1))
                .andExpect(jsonPath("$.totalCost").value(0.00));

        Trip trip = tripRepository.findAll().get(0);
        Long tripId = trip.getId();

        // 2. Default categories should be automatically initialized (7 default categories)
        mockMvc.perform(get("/api/trips/" + tripId + "/categories")
                        .with(user("sub-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(7)));

        TripCategory foodCat = categoryRepository.findByTripIdAndNameIgnoreCase(tripId, "Food").orElseThrow();
        Long foodCatId = foodCat.getId();

        // 3. Alice adds Bob and Charlie to the Trip
        String addBobJson = """
                {
                    "displayName": "Bob",
                    "invitedEmail": "bob@example.com",
                    "targetBudget": 5000.00,
                    "role": "MEMBER"
                }
                """;
        mockMvc.perform(post("/api/trips/" + tripId + "/members")
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addBobJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("Bob"));

        String addCharlieJson = """
                {
                    "displayName": "Charlie",
                    "invitedEmail": "charlie@example.com",
                    "role": "MEMBER"
                }
                """;
        mockMvc.perform(post("/api/trips/" + tripId + "/members")
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(addCharlieJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.displayName").value("Charlie"));

        TripMember aliceMember = memberRepository.findByTripIdAndUserId(tripId, alice.getId()).orElseThrow();
        TripMember bobMember = memberRepository.findByTripIdAndUserId(tripId, bob.getId()).orElseThrow();
        TripMember charlieMember = memberRepository.findByTripIdAndUserId(tripId, charlie.getId()).orElseThrow();

        // 4. Bob records Expense 1: ৳1,200 shared only between Alice and Bob (Charlie NOT selected!)
        String exp1Json = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Seafood Lunch",
                    "amount": 1200.00,
                    "categoryId": %d,
                    "note": "Only Alice and Bob ate",
                    "expenseDate": "2026-11-20",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d, %d]
                }
                """, bobMember.getId(), foodCatId, aliceMember.getId(), bobMember.getId());

        mockMvc.perform(post("/api/trips/" + tripId + "/expenses")
                        .with(user("sub-bob"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(exp1Json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(1200.00))
                .andExpect(jsonPath("$.splits", hasSize(2)))
                .andExpect(jsonPath("$.splits[0].shareAmount").value(600.00))
                .andExpect(jsonPath("$.splits[1].shareAmount").value(600.00));

        // 5. Alice records Expense 2: ৳1,500 paid by Alice, shared only with Charlie (Alice excluded from split!)
        String exp2Json = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Charlie Train Ticket",
                    "amount": 1500.00,
                    "categoryId": %d,
                    "note": "Paid by Alice for Charlie",
                    "expenseDate": "2026-11-20",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d]
                }
                """, aliceMember.getId(), foodCatId, charlieMember.getId());

        mockMvc.perform(post("/api/trips/" + tripId + "/expenses")
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(exp2Json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(1500.00))
                .andExpect(jsonPath("$.splits", hasSize(1)))
                .andExpect(jsonPath("$.splits[0].memberDisplayName").value("Charlie"))
                .andExpect(jsonPath("$.splits[0].shareAmount").value(1500.00));

        // Verify Trip response includes totalCost = 2700.00
        mockMvc.perform(get("/api/trips/" + tripId)
                        .with(user("sub-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalCost").value(2700.00));

        // 6. Verify Settlement Summary:
        // Total Expenses = 1200 + 1500 = 2700
        // Bob: paid 1200, share 600 -> Net +600
        // Alice: paid 1500, share 600 -> Net +900
        // Charlie: paid 0, share 1500 -> Net -1500
        mockMvc.perform(get("/api/trips/" + tripId + "/settlements")
                        .with(user("sub-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("OUTSTANDING"))
                .andExpect(jsonPath("$.totalExpenses").value(2700.00));

        // 7. Charlie records settlement payment to Alice (৳900)
        String payment1Json = String.format("""
                {
                    "payerMemberId": %d,
                    "receiverMemberId": %d,
                    "amount": 900.00,
                    "paymentDate": "2026-11-21",
                    "note": "Transfer via bKash"
                }
                """, charlieMember.getId(), aliceMember.getId());

        mockMvc.perform(post("/api/trips/" + tripId + "/settlements/payments")
                        .with(user("sub-charlie"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payment1Json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount").value(900.00));

        // Now trip should be PARTIALLY_SETTLED
        mockMvc.perform(get("/api/trips/" + tripId + "/settlements")
                        .with(user("sub-charlie")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("PARTIALLY_SETTLED"));

        // Charlie pays Bob remaining ৳600
        String payment2Json = String.format("""
                {
                    "payerMemberId": %d,
                    "receiverMemberId": %d,
                    "amount": 600.00,
                    "paymentDate": "2026-11-21",
                    "note": "Final transfer"
                }
                """, charlieMember.getId(), bobMember.getId());

        mockMvc.perform(post("/api/trips/" + tripId + "/settlements/payments")
                        .with(user("sub-charlie"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payment2Json))
                .andExpect(status().isCreated());

        // Now trip should be fully SETTLED!
        mockMvc.perform(get("/api/trips/" + tripId + "/settlements")
                        .with(user("sub-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("SETTLED"));

        // 8. Trip Summary Dashboard check
        mockMvc.perform(get("/api/trips/" + tripId + "/summary")
                        .with(user("sub-bob")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Cox's Bazar Tour"))
                .andExpect(jsonPath("$.totalExpenseAmount").value(2700.00))
                .andExpect(jsonPath("$.totalExpenseCount").value(2))
                .andExpect(jsonPath("$.totalSettlementPayments").value(1500.00))
                .andExpect(jsonPath("$.members", hasSize(3)))
                .andExpect(jsonPath("$.categoryBreakdown", hasSize(1)))
                .andExpect(jsonPath("$.settlementSummary.status").value("SETTLED"));
    }

    @Test
    @DisplayName("Security & Access Control: Non-member cannot access private trip information")
    void testNonMemberForbidden() throws Exception {
        Trip trip = tripRepository.save(new Trip(
                "Private Trip", "Secret", "Sylhet", LocalDate.now(), LocalDate.now().plusDays(2), alice.getId(), "BDT"
        ));
        memberRepository.save(new TripMember(trip.getId(), alice.getId(), "Alice", alice.getEmail(), null,
                TripMemberRole.OWNER, TripMemberStatus.ACTIVE));

        // Outsider attempts to view trip -> 403 Forbidden
        mockMvc.perform(get("/api/trips/" + trip.getId()).with(user("sub-outsider")))
                .andExpect(status().isForbidden());

        // Outsider attempts to view expenses -> 403 Forbidden
        mockMvc.perform(get("/api/trips/" + trip.getId() + "/expenses").with(user("sub-outsider")))
                .andExpect(status().isForbidden());

        // Outsider attempts to view summary -> 403 Forbidden
        mockMvc.perform(get("/api/trips/" + trip.getId() + "/summary").with(user("sub-outsider")))
                .andExpect(status().isForbidden());
    }

    @Test
    @DisplayName("Trip Owner can remove member who has recorded expenses")
    void testRemoveMemberWithFinancialHistory() throws Exception {
        Trip trip = tripRepository.save(new Trip(
                "Beach Trip", null, null, null, null, alice.getId(), "BDT"
        ));
        TripMember aliceM = memberRepository.save(new TripMember(trip.getId(), alice.getId(), "Alice", alice.getEmail(), null,
                TripMemberRole.OWNER, TripMemberStatus.ACTIVE));
        TripMember bobM = memberRepository.save(new TripMember(trip.getId(), bob.getId(), "Bob", bob.getEmail(), null,
                TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));

        TripCategory cat = categoryRepository.save(new TripCategory(trip.getId(), "General"));

        // Bob paid an expense
        TripExpense exp = expenseRepository.save(new TripExpense(
                trip.getId(), bobM.getId(), bob.getId(), "Snacks", new BigDecimal("50.00"), cat.getId(), null, LocalDate.now(), SplitType.EQUAL
        ));
        splitRepository.save(new TripExpenseSplit(exp.getId(), bobM.getId(), new BigDecimal("50.00")));

        // Alice removes Bob -> 204 No Content
        mockMvc.perform(delete("/api/trips/" + trip.getId() + "/members/" + bobM.getId())
                        .with(user("sub-alice"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        // Verify Bob is deleted and Bob's expense is cleaned up
        org.junit.jupiter.api.Assertions.assertTrue(memberRepository.findById(bobM.getId()).isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(expenseRepository.findById(exp.getId()).isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(splitRepository.findByTripMemberId(bobM.getId()).isEmpty());
    }

    @Test
    @DisplayName("Removing member who is part of other expenses' splits rebalances the splits")
    void testRemoveMemberWhoIsInSplitsRebalancesSplits() throws Exception {
        Trip trip = tripRepository.save(new Trip(
                "Cox's Bazar Trip", null, null, null, null, alice.getId(), "BDT"
        ));
        TripMember aliceM = memberRepository.save(new TripMember(trip.getId(), alice.getId(), "Alice", alice.getEmail(), null,
                TripMemberRole.OWNER, TripMemberStatus.ACTIVE));
        TripMember bobM = memberRepository.save(new TripMember(trip.getId(), bob.getId(), "Bob", bob.getEmail(), null,
                TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));

        TripCategory cat = categoryRepository.save(new TripCategory(trip.getId(), "Transport"));

        // Alice paid 1550 BDT, shared equally between Alice and Bob (775 each)
        TripExpense exp = expenseRepository.save(new TripExpense(
                trip.getId(), aliceM.getId(), alice.getId(), "Train Ticket", new BigDecimal("1550.00"), cat.getId(), null, LocalDate.now(), SplitType.EQUAL
        ));
        splitRepository.save(new TripExpenseSplit(exp.getId(), aliceM.getId(), new BigDecimal("775.00")));
        splitRepository.save(new TripExpenseSplit(exp.getId(), bobM.getId(), new BigDecimal("775.00")));

        // Alice removes Bob -> 204 No Content
        mockMvc.perform(delete("/api/trips/" + trip.getId() + "/members/" + bobM.getId())
                        .with(user("sub-alice"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        // Verify Bob is deleted
        org.junit.jupiter.api.Assertions.assertTrue(memberRepository.findById(bobM.getId()).isEmpty());

        // Verify the remaining split for the expense is rebalanced to Alice for 1550.00
        List<TripExpenseSplit> splits = splitRepository.findByTripExpenseId(exp.getId());
        org.junit.jupiter.api.Assertions.assertEquals(1, splits.size());
        org.junit.jupiter.api.Assertions.assertEquals(aliceM.getId(), splits.get(0).getTripMemberId());
        org.junit.jupiter.api.Assertions.assertEquals(0, new BigDecimal("1550.00").compareTo(splits.get(0).getShareAmount()));
    }

    @Test
    void testDeleteTripByOwnerAndOutsiderForbidden() throws Exception {
        Trip trip = tripRepository.save(new Trip("Delete Test Trip", "Trip to be deleted", "Chittagong",
                LocalDate.now(), LocalDate.now().plusDays(2), alice.getId(), "BDT"));

        TripMember aliceM = memberRepository.save(new TripMember(trip.getId(), alice.getId(), "Alice", alice.getEmail(), null,
                TripMemberRole.OWNER, TripMemberStatus.ACTIVE));
        TripMember bobM = memberRepository.save(new TripMember(trip.getId(), bob.getId(), "Bob", bob.getEmail(), null,
                TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));

        TripCategory cat = categoryRepository.save(new TripCategory(trip.getId(), "Transport"));
        TripExpense exp = expenseRepository.save(new TripExpense(
                trip.getId(), aliceM.getId(), alice.getId(), "Bus", new BigDecimal("100.00"), cat.getId(), null, LocalDate.now(), SplitType.EQUAL
        ));
        splitRepository.save(new TripExpenseSplit(exp.getId(), aliceM.getId(), new BigDecimal("50.00")));
        splitRepository.save(new TripExpenseSplit(exp.getId(), bobM.getId(), new BigDecimal("50.00")));

        // Bob (non-owner) tries to delete trip -> 403 Forbidden
        mockMvc.perform(delete("/api/trips/" + trip.getId())
                        .with(user("sub-bob"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // Alice (owner) deletes trip -> 204 No Content
        mockMvc.perform(delete("/api/trips/" + trip.getId())
                        .with(user("sub-alice"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        // Verify trip and children are completely deleted
        org.junit.jupiter.api.Assertions.assertTrue(tripRepository.findById(trip.getId()).isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(expenseRepository.findByTripIdOrderByExpenseDateDescCreatedAtDesc(trip.getId()).isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(memberRepository.findByTripIdOrderByCreatedAtAsc(trip.getId()).isEmpty());
        org.junit.jupiter.api.Assertions.assertTrue(categoryRepository.findByTripIdOrderByNameAsc(trip.getId()).isEmpty());
    }

    @Test
    @DisplayName("Update Trip Expense: Owner or Creator can update expense details and recalculate splits")
    void testUpdateTripExpense() throws Exception {
        Trip trip = tripRepository.save(new Trip("Update Trip", "Test", "Sylhet", LocalDate.now(), LocalDate.now().plusDays(2), alice.getId(), "BDT"));
        TripCategory cat = categoryRepository.save(new TripCategory(trip.getId(), "Food"));
        TripMember aliceM = memberRepository.save(new TripMember(trip.getId(), alice.getId(), "Alice", "alice@example.com", BigDecimal.ZERO, TripMemberRole.OWNER, TripMemberStatus.ACTIVE));
        TripMember bobM = memberRepository.save(new TripMember(trip.getId(), bob.getId(), "Bob", "bob@example.com", BigDecimal.ZERO, TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));

        TripExpense exp = expenseRepository.save(new TripExpense(trip.getId(), aliceM.getId(), alice.getId(), "Lunch", new BigDecimal("100.00"), cat.getId(), "Old note", LocalDate.now(), SplitType.EQUAL));
        splitRepository.save(new TripExpenseSplit(exp.getId(), aliceM.getId(), new BigDecimal("50.00")));
        splitRepository.save(new TripExpenseSplit(exp.getId(), bobM.getId(), new BigDecimal("50.00")));

        String updateJson = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Dinner Buffet",
                    "amount": 250.00,
                    "categoryId": %d,
                    "note": "Updated note",
                    "expenseDate": "%s",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d, %d]
                }
                """, aliceM.getId(), cat.getId(), LocalDate.now(), aliceM.getId(), bobM.getId());

        mockMvc.perform(put("/api/trips/" + trip.getId() + "/expenses/" + exp.getId())
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updateJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Dinner Buffet"))
                .andExpect(jsonPath("$.amount").value(250.00))
                .andExpect(jsonPath("$.splits", hasSize(2)))
                .andExpect(jsonPath("$.splits[0].shareAmount").value(125.00))
                .andExpect(jsonPath("$.splits[1].shareAmount").value(125.00));
    }

    @Test
    @DisplayName("Trip Reopen: Reopening a completed trip persists ACTIVE status and does not revert to COMPLETED")
    void testMarkCompletedAndReopenTrip() throws Exception {
        Trip trip = tripRepository.save(new Trip("Reopen Test Trip", "Testing reopen lifecycle", "Dhaka",
                LocalDate.now(), LocalDate.now().plusDays(1), alice.getId(), "BDT"));
        TripCategory cat = categoryRepository.save(new TripCategory(trip.getId(), "General"));
        TripMember aliceM = memberRepository.save(new TripMember(trip.getId(), alice.getId(), "Alice", alice.getEmail(), null,
                TripMemberRole.OWNER, TripMemberStatus.ACTIVE));

        // Create an expense with Alice as sole participant so balance is settled (net 0)
        TripExpense exp = expenseRepository.save(new TripExpense(
                trip.getId(), aliceM.getId(), alice.getId(), "Taxi", new BigDecimal("500.00"), cat.getId(), null, LocalDate.now(), SplitType.EQUAL
        ));
        splitRepository.save(new TripExpenseSplit(exp.getId(), aliceM.getId(), new BigDecimal("500.00")));

        // 1. Mark trip completed
        mockMvc.perform(post("/api/trips/" + trip.getId() + "/complete")
                        .with(user("sub-alice"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("COMPLETED"));

        // Verify status in DB is COMPLETED
        Trip tripInDb = tripRepository.findById(trip.getId()).orElseThrow();
        org.junit.jupiter.api.Assertions.assertEquals(TripStatus.COMPLETED, tripInDb.getStatus());

        // 2. Reopen trip
        mockMvc.perform(post("/api/trips/" + trip.getId() + "/reopen")
                        .with(user("sub-alice"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 3. Fetch summary -> MUST REMAIN ACTIVE even though balances are settled!
        mockMvc.perform(get("/api/trips/" + trip.getId() + "/summary")
                        .with(user("sub-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.settlementSummary.status").value("SETTLED"));

        // 4. Fetch trip -> MUST REMAIN ACTIVE!
        mockMvc.perform(get("/api/trips/" + trip.getId())
                        .with(user("sub-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // 5. Adding new expenses MUST be permitted on reopened trip
        String newExpJson = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Dinner",
                    "amount": 300.00,
                    "categoryId": %d,
                    "expenseDate": "%s",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d]
                }
                """, aliceM.getId(), cat.getId(), LocalDate.now(), aliceM.getId());

        mockMvc.perform(post("/api/trips/" + trip.getId() + "/expenses")
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(newExpJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Dinner"));
    }

    @Test
    @DisplayName("Expense Permissions: Owner can edit/delete any expense, member can only insert/edit/delete own expenses, others are read-only")
    void testExpensePermissionsForOwnerAndMember() throws Exception {
        Trip trip = tripRepository.save(new Trip("Permissions Trip", "Test", "Sylhet", LocalDate.now(), LocalDate.now().plusDays(2), alice.getId(), "BDT"));
        TripCategory cat = categoryRepository.save(new TripCategory(trip.getId(), "Food"));
        TripMember aliceM = memberRepository.save(new TripMember(trip.getId(), alice.getId(), "Alice", "alice@example.com", BigDecimal.ZERO, TripMemberRole.OWNER, TripMemberStatus.ACTIVE));
        TripMember bobM = memberRepository.save(new TripMember(trip.getId(), bob.getId(), "Bob", "bob@example.com", BigDecimal.ZERO, TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));

        // 1. Non-owner (Bob) attempts to insert expense paid by Alice -> 403 Forbidden
        String bobTriesAliceExpense = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Unauthorized Expense",
                    "amount": 200.00,
                    "categoryId": %d,
                    "expenseDate": "%s",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d, %d]
                }
                """, aliceM.getId(), cat.getId(), LocalDate.now(), aliceM.getId(), bobM.getId());

        mockMvc.perform(post("/api/trips/" + trip.getId() + "/expenses")
                        .with(user("sub-bob"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bobTriesAliceExpense))
                .andExpect(status().isForbidden());

        // 2. Non-owner (Bob) inserts expense paid by Bob -> 201 Created
        String bobOwnExpense = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Bob Lunch",
                    "amount": 200.00,
                    "categoryId": %d,
                    "expenseDate": "%s",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d, %d]
                }
                """, bobM.getId(), cat.getId(), LocalDate.now(), aliceM.getId(), bobM.getId());

        String bobExpResult = mockMvc.perform(post("/api/trips/" + trip.getId() + "/expenses")
                        .with(user("sub-bob"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(bobOwnExpense))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long bobExpId = ((Number) com.jayway.jsonpath.JsonPath.read(bobExpResult, "$.id")).longValue();

        // 3. Owner (Alice) creates an expense paid by Alice
        String aliceOwnExpense = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Alice Snacks",
                    "amount": 100.00,
                    "categoryId": %d,
                    "expenseDate": "%s",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d, %d]
                }
                """, aliceM.getId(), cat.getId(), LocalDate.now(), aliceM.getId(), bobM.getId());

        String aliceExpResult = mockMvc.perform(post("/api/trips/" + trip.getId() + "/expenses")
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aliceOwnExpense))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        Long aliceExpId = ((Number) com.jayway.jsonpath.JsonPath.read(aliceExpResult, "$.id")).longValue();

        // 4. Verify read-only flags for Bob:
        // On Alice's expense -> canEdit: false, canDelete: false (read only)
        // On Bob's expense -> canEdit: true, canDelete: true
        mockMvc.perform(get("/api/trips/" + trip.getId() + "/expenses")
                        .with(user("sub-bob")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + aliceExpId + ")].canEdit").value(false))
                .andExpect(jsonPath("$[?(@.id == " + aliceExpId + ")].canDelete").value(false))
                .andExpect(jsonPath("$[?(@.id == " + bobExpId + ")].canEdit").value(true))
                .andExpect(jsonPath("$[?(@.id == " + bobExpId + ")].canDelete").value(true));

        // 5. Verify flags for Owner (Alice):
        // On both expenses -> canEdit: true, canDelete: true
        mockMvc.perform(get("/api/trips/" + trip.getId() + "/expenses")
                        .with(user("sub-alice")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[?(@.id == " + aliceExpId + ")].canEdit").value(true))
                .andExpect(jsonPath("$[?(@.id == " + aliceExpId + ")].canDelete").value(true))
                .andExpect(jsonPath("$[?(@.id == " + bobExpId + ")].canEdit").value(true))
                .andExpect(jsonPath("$[?(@.id == " + bobExpId + ")].canDelete").value(true));

        // 6. Bob tries to edit Alice's expense -> 403 Forbidden
        String editAliceExp = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Hacked Alice Title",
                    "amount": 150.00,
                    "categoryId": %d,
                    "expenseDate": "%s",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d, %d]
                }
                """, aliceM.getId(), cat.getId(), LocalDate.now(), aliceM.getId(), bobM.getId());

        mockMvc.perform(put("/api/trips/" + trip.getId() + "/expenses/" + aliceExpId)
                        .with(user("sub-bob"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(editAliceExp))
                .andExpect(status().isForbidden());

        // 7. Bob tries to delete Alice's expense -> 403 Forbidden
        mockMvc.perform(delete("/api/trips/" + trip.getId() + "/expenses/" + aliceExpId)
                        .with(user("sub-bob"))
                        .with(csrf()))
                .andExpect(status().isForbidden());

        // 8. Owner (Alice) CAN edit Bob's expense -> 200 OK
        String aliceEditsBobExp = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Bob Lunch (Owner Approved)",
                    "amount": 220.00,
                    "categoryId": %d,
                    "expenseDate": "%s",
                    "splitType": "EQUAL",
                    "participantMemberIds": [%d, %d]
                }
                """, bobM.getId(), cat.getId(), LocalDate.now(), aliceM.getId(), bobM.getId());

        mockMvc.perform(put("/api/trips/" + trip.getId() + "/expenses/" + bobExpId)
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(aliceEditsBobExp))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Bob Lunch (Owner Approved)"))
                .andExpect(jsonPath("$.amount").value(220.00));

        // 9. Owner (Alice) CAN delete Bob's expense -> 204 No Content
        mockMvc.perform(delete("/api/trips/" + trip.getId() + "/expenses/" + bobExpId)
                        .with(user("sub-alice"))
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }

    @Test
    @DisplayName("Default select all active members when participantMemberIds is omitted")
    void testDefaultSharedAllMembersWhenParticipantsOmitted() throws Exception {
        Trip trip = tripRepository.save(new Trip("Default Split Trip", "Test", "Dhaka", LocalDate.now(), LocalDate.now().plusDays(1), alice.getId(), "BDT"));
        TripCategory cat = categoryRepository.save(new TripCategory(trip.getId(), "General"));
        TripMember aliceM = memberRepository.save(new TripMember(trip.getId(), alice.getId(), "Alice", "alice@example.com", BigDecimal.ZERO, TripMemberRole.OWNER, TripMemberStatus.ACTIVE));
        TripMember bobM = memberRepository.save(new TripMember(trip.getId(), bob.getId(), "Bob", "bob@example.com", BigDecimal.ZERO, TripMemberRole.MEMBER, TripMemberStatus.ACTIVE));

        String jsonWithoutParticipants = String.format("""
                {
                    "paidByMemberId": %d,
                    "title": "Group Dinner",
                    "amount": 1000.00,
                    "categoryId": %d,
                    "expenseDate": "%s",
                    "splitType": "EQUAL"
                }
                """, aliceM.getId(), cat.getId(), LocalDate.now());

        mockMvc.perform(post("/api/trips/" + trip.getId() + "/expenses")
                        .with(user("sub-alice"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(jsonWithoutParticipants))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.splits", hasSize(2)))
                .andExpect(jsonPath("$.splits[0].shareAmount").value(500.00))
                .andExpect(jsonPath("$.splits[1].shareAmount").value(500.00));
    }
}
