package com.forkan.expenses.ledger;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.hamcrest.Matchers.equalTo;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "spring.datasource.url=jdbc:h2:mem:ledger-tests;DB_CLOSE_DELAY=-1"
})
@AutoConfigureMockMvc
class LedgerIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private LedgerEntryRepository ledgerRepository;

    @Autowired
    private LedgerPaymentRepository paymentRepository;

    @BeforeEach
    void cleanUp() {
        paymentRepository.deleteAll();
        ledgerRepository.deleteAll();
    }

    @Test
    void userCreatesReceivableAndPayableEntriesAndGetsSummary() throws Exception {
        // 1. User A creates a RECEIVABLE entry (Lent 1500 to Rahim)
        mockMvc.perform(post("/api/ledger")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personName": "Rahim",
                                  "type": "RECEIVABLE",
                                  "amount": 1500.00,
                                  "entryDate": "2026-11-20",
                                  "dueDate": "2026-11-30",
                                  "note": "Office lunch advance"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.personName", equalTo("Rahim")))
                .andExpect(jsonPath("$.type", equalTo("RECEIVABLE")))
                .andExpect(jsonPath("$.amount", equalTo(1500.0)))
                .andExpect(jsonPath("$.settledAmount", equalTo(0)))
                .andExpect(jsonPath("$.remainingAmount", equalTo(1500.0)))
                .andExpect(jsonPath("$.status", equalTo("PENDING")));

        // 2. User A creates a PAYABLE entry (Borrowed 500 from Karim)
        mockMvc.perform(post("/api/ledger")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "personName": "Karim",
                                  "type": "PAYABLE",
                                  "amount": 500.00,
                                  "entryDate": "2026-11-22",
                                  "note": "Taxi fare borrowed"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.personName", equalTo("Karim")))
                .andExpect(jsonPath("$.type", equalTo("PAYABLE")))
                .andExpect(jsonPath("$.status", equalTo("PENDING")));

        // 3. User A gets entries
        mockMvc.perform(get("/api/ledger")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)));

        // 4. User A checks summary
        // totalReceivable = 1500, totalPayable = 500, netBalance = 1000
        mockMvc.perform(get("/api/ledger/summary")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceivable", equalTo(1500.0)))
                .andExpect(jsonPath("$.totalPayable", equalTo(500.0)))
                .andExpect(jsonPath("$.netBalance", equalTo(1000.0)))
                .andExpect(jsonPath("$.pendingCount", equalTo(2)))
                .andExpect(jsonPath("$.persons", hasSize(2)));
    }

    @Test
    void userRecordsPartialSettlementAndTracksPaymentHistory() throws Exception {
        // Create an entry for 1000.00 lent to Farhan
        LedgerEntry entry = new LedgerEntry(
                "sub-user-a",
                "Farhan",
                LedgerType.RECEIVABLE,
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 11, 1),
                null,
                LedgerStatus.PENDING,
                "Project advance"
        );
        entry = ledgerRepository.save(entry);

        // 1. Record partial payment of 300.00
        mockMvc.perform(post("/api/ledger/" + entry.getId() + "/payments")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 300.00,
                                  "paymentDate": "2026-11-15",
                                  "note": "Paid 300 via bKash"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.settledAmount", equalTo(300.0)))
                .andExpect(jsonPath("$.remainingAmount", equalTo(700.0)))
                .andExpect(jsonPath("$.status", equalTo("PARTIALLY_SETTLED")))
                .andExpect(jsonPath("$.payments", hasSize(1)));

        // Verify summary reflects partial settlement: totalReceivable should now be 700.00
        mockMvc.perform(get("/api/ledger/summary")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceivable", equalTo(700.0)))
                .andExpect(jsonPath("$.totalSettled", equalTo(300.0)))
                .andExpect(jsonPath("$.partiallySettledCount", equalTo(1)));

        // 2. Record second payment of 700.00 (completing full settlement)
        mockMvc.perform(post("/api/ledger/" + entry.getId() + "/payments")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 700.00,
                                  "paymentDate": "2026-11-24",
                                  "note": "Final settlement in cash"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.settledAmount", equalTo(1000.0)))
                .andExpect(jsonPath("$.remainingAmount", equalTo(0.0)))
                .andExpect(jsonPath("$.status", equalTo("SETTLED")))
                .andExpect(jsonPath("$.payments", hasSize(2)));

        // 3. Get payments history endpoint
        mockMvc.perform(get("/api/ledger/" + entry.getId() + "/payments")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].amount", equalTo(700.0)))
                .andExpect(jsonPath("$[1].amount", equalTo(300.0)));

        // 4. Delete the second payment (700) -> status should revert to PARTIALLY_SETTLED
        var payments = paymentRepository.findAllByUserIdAndLedgerEntryIdOrderByPaymentDateDescIdDesc("sub-user-a", entry.getId());
        Long paymentToDeleteId = payments.get(0).getId();

        mockMvc.perform(delete("/api/ledger/" + entry.getId() + "/payments/" + paymentToDeleteId)
                        .with(user("sub-user-a"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.settledAmount", equalTo(300.0)))
                .andExpect(jsonPath("$.remainingAmount", equalTo(700.0)))
                .andExpect(jsonPath("$.status", equalTo("PARTIALLY_SETTLED")))
                .andExpect(jsonPath("$.payments", hasSize(1)));
    }

    @Test
    void paymentExceedingRemainingAmountIsRejected() throws Exception {
        LedgerEntry entry = new LedgerEntry(
                "sub-user-a",
                "Shakil",
                LedgerType.RECEIVABLE,
                new BigDecimal("500.00"),
                LocalDate.of(2026, 11, 1),
                null,
                LedgerStatus.PENDING,
                "Snacks"
        );
        entry = ledgerRepository.save(entry);

        // Attempting to pay 600 for a 500 due must fail
        mockMvc.perform(post("/api/ledger/" + entry.getId() + "/payments")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 600.00,
                                  "paymentDate": "2026-11-24",
                                  "note": "Too much"
                                }
                                """))
                .andExpect(status().isConflict()); // ApiExceptionHandler maps IllegalArgumentException to 409 CONFLICT
    }

    @Test
    void userUpdatesStatusAndSettlement() throws Exception {
        // Create entry
        LedgerEntry entry = new LedgerEntry(
                "sub-user-a",
                "Jamal",
                LedgerType.RECEIVABLE,
                new BigDecimal("800.00"),
                LocalDate.of(2026, 11, 10),
                null,
                LedgerStatus.PENDING,
                "Borrowed for groceries"
        );
        entry = ledgerRepository.save(entry);

        // Toggle status to SETTLED
        mockMvc.perform(patch("/api/ledger/" + entry.getId() + "/status")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "status": "SETTLED",
                                  "settledDate": "2026-11-24"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status", equalTo("SETTLED")))
                .andExpect(jsonPath("$.settledDate", equalTo("2026-11-24")));

        // Check summary reflects settled status (pending amount is now 0)
        mockMvc.perform(get("/api/ledger/summary")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalReceivable", equalTo(0)))
                .andExpect(jsonPath("$.pendingCount", equalTo(0)))
                .andExpect(jsonPath("$.settledCount", equalTo(1)));
    }

    @Test
    void userDeletesEntry() throws Exception {
        LedgerEntry entry = new LedgerEntry(
                "sub-user-a",
                "Rafiq",
                LedgerType.PAYABLE,
                new BigDecimal("250.00"),
                LocalDate.of(2026, 11, 15),
                null,
                LedgerStatus.PENDING,
                "Coffee"
        );
        entry = ledgerRepository.save(entry);

        mockMvc.perform(delete("/api/ledger/" + entry.getId())
                        .with(user("sub-user-a"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/ledger")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));
    }

    @Test
    void dataIsolationBetweenUsers() throws Exception {
        // User A entry
        LedgerEntry entryA = new LedgerEntry(
                "sub-user-a",
                "Secret Loan",
                LedgerType.RECEIVABLE,
                new BigDecimal("5000.00"),
                LocalDate.of(2026, 11, 1),
                null,
                LedgerStatus.PENDING,
                "Private"
        );
        entryA = ledgerRepository.save(entryA);

        // User B cannot see User A's entries
        mockMvc.perform(get("/api/ledger")
                        .with(user("sub-user-b")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // User B cannot record payment on User A's entry (returns 404)
        mockMvc.perform(post("/api/ledger/" + entryA.getId() + "/payments")
                        .with(user("sub-user-b"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"amount\":100.00,\"paymentDate\":\"2026-11-24\"}"))
                .andExpect(status().isNotFound());

        // User B cannot delete User A's entry (returns 404)
        mockMvc.perform(delete("/api/ledger/" + entryA.getId())
                        .with(user("sub-user-b"))
                        .with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void userAddsMoreAmountToExistingEntryAndTracksTimeline() throws Exception {
        // 1. Initial entry: Lent 1000 to Tarek
        LedgerEntry entry = new LedgerEntry(
                "sub-user-a",
                "Tarek",
                LedgerType.RECEIVABLE,
                new BigDecimal("1000.00"),
                LocalDate.of(2026, 11, 20),
                null,
                LedgerStatus.PENDING,
                "Initial loan"
        );
        entry = ledgerRepository.save(entry);

        // 2. User adds more amount: 500 more borrowed by Tarek (ADD_AMOUNT)
        mockMvc.perform(post("/api/ledger/" + entry.getId() + "/payments")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 500.00,
                                  "paymentDate": "2026-11-22",
                                  "note": "Took more for grocery",
                                  "paymentType": "ADD_AMOUNT"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount", equalTo(1500.0)))
                .andExpect(jsonPath("$.settledAmount", equalTo(0.0)))
                .andExpect(jsonPath("$.remainingAmount", equalTo(1500.0)))
                .andExpect(jsonPath("$.status", equalTo("PENDING")))
                .andExpect(jsonPath("$.payments", hasSize(1)))
                .andExpect(jsonPath("$.payments[0].paymentType", equalTo("ADD_AMOUNT")));

        // 3. User records settlement payment: 600 paid back by Tarek (SETTLEMENT)
        mockMvc.perform(post("/api/ledger/" + entry.getId() + "/payments")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "amount": 600.00,
                                  "paymentDate": "2026-11-23",
                                  "note": "Paid part via bKash",
                                  "paymentType": "SETTLEMENT"
                                }
                                """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.amount", equalTo(1500.0)))
                .andExpect(jsonPath("$.settledAmount", equalTo(600.0)))
                .andExpect(jsonPath("$.remainingAmount", equalTo(900.0)))
                .andExpect(jsonPath("$.status", equalTo("PARTIALLY_SETTLED")))
                .andExpect(jsonPath("$.payments", hasSize(2)));
    }

    @Test
    void pendingStatusFilterIncludesPartiallySettledAndExcludesFullySettled() throws Exception {
        ledgerRepository.save(new LedgerEntry(
                "sub-user-a",
                "Unpaid Person",
                LedgerType.RECEIVABLE,
                new BigDecimal("1000.00"),
                BigDecimal.ZERO,
                LocalDate.of(2026, 11, 20),
                null,
                LedgerStatus.PENDING,
                "Pending entry"
        ));
        ledgerRepository.save(new LedgerEntry(
                "sub-user-a",
                "Partial Person",
                LedgerType.RECEIVABLE,
                new BigDecimal("1000.00"),
                new BigDecimal("400.00"),
                LocalDate.of(2026, 11, 21),
                null,
                LedgerStatus.PARTIALLY_SETTLED,
                "Partially settled entry"
        ));
        ledgerRepository.save(new LedgerEntry(
                "sub-user-a",
                "Settled Person",
                LedgerType.PAYABLE,
                new BigDecimal("500.00"),
                new BigDecimal("500.00"),
                LocalDate.of(2026, 11, 22),
                null,
                LedgerStatus.SETTLED,
                "Fully settled entry"
        ));

        // PENDING filter returns both PENDING and PARTIALLY_SETTLED entries
        mockMvc.perform(get("/api/ledger")
                        .param("status", "PENDING")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].personName", equalTo("Partial Person")))
                .andExpect(jsonPath("$[0].remainingAmount", equalTo(600.0)))
                .andExpect(jsonPath("$[0].amount", equalTo(1000.0)))
                .andExpect(jsonPath("$[1].personName", equalTo("Unpaid Person")));

        // PARTIALLY_SETTLED filter returns only partially settled entries
        mockMvc.perform(get("/api/ledger")
                        .param("status", "PARTIALLY_SETTLED")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].personName", equalTo("Partial Person")));

        // SETTLED filter returns only fully settled entries
        mockMvc.perform(get("/api/ledger")
                        .param("status", "SETTLED")
                        .with(user("sub-user-a")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].personName", equalTo("Settled Person")));
    }
}
