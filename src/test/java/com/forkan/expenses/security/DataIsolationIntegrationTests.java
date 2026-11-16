package com.forkan.expenses.security;

import com.forkan.expenses.category.Category;
import com.forkan.expenses.category.CategoryRepository;
import com.forkan.expenses.expense.Expense;
import com.forkan.expenses.expense.ExpenseRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;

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
        "spring.datasource.url=jdbc:h2:mem:isolation-tests;DB_CLOSE_DELAY=-1",
        "app.legacy-migration.owner-sub=authorized-owner-sub",
        "app.legacy-migration.secret-key=topsecret123"
})
@AutoConfigureMockMvc
class DataIsolationIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void cleanUp() {
        expenseRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void userACreatesDataSuccessfully() throws Exception {
        // Create Category for User A
        mockMvc.perform(post("/api/categories")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Groceries\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Groceries"));

        // Create Expense for User A
        mockMvc.perform(post("/api/expenses")
                        .with(user("sub-user-a"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Apples\",\"amount\":15.50,\"category\":\"Groceries\",\"expenseDate\":\"2026-11-16\",\"note\":\"Fresh apples\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Apples"))
                .andExpect(jsonPath("$.amount").value(15.50));
    }

    @Test
    void userBCannotAccessOrModifyUserAExpenses() throws Exception {
        // Prepare User A's category and expense directly
        Category catA = categoryRepository.save(new Category("Groceries", "sub-user-a"));
        Expense expA = expenseRepository.save(new Expense("Apples", new BigDecimal("15.50"), "Groceries", LocalDate.now(), "User A only", "sub-user-a"));
        Long expAId = expA.getId();

        // Perform actions as User B
        // 1. User B list expenses -> should be empty
        mockMvc.perform(get("/api/expenses").with(user("sub-user-b")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // 2. User B gets User A's expense by id -> 404
        mockMvc.perform(get("/api/expenses/" + expAId).with(user("sub-user-b")))
                .andExpect(status().isNotFound());

        // 3. User B tries to update User A's expense -> 404
        mockMvc.perform(put("/api/expenses/" + expAId)
                        .with(user("sub-user-b"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\":\"Hacked\",\"amount\":999.00,\"category\":\"Groceries\",\"expenseDate\":\"2026-11-16\"}"))
                .andExpect(status().isNotFound());

        // 4. User B tries to delete User A's expense -> 404
        mockMvc.perform(delete("/api/expenses/" + expAId)
                        .with(user("sub-user-b"))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        // 5. User B summary is 0
        mockMvc.perform(get("/api/expenses/summary").with(user("sub-user-b")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(0))
                .andExpect(jsonPath("$.totalItems").value(0));
    }

    @Test
    void userBCanCreateSameCategoryNameWithoutConflict() throws Exception {
        // User A creates "Food"
        categoryRepository.save(new Category("Food", "sub-user-a"));

        // User B creates "Food" -> should succeed
        mockMvc.perform(post("/api/categories")
                        .with(user("sub-user-b"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Food\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Food"));

        // User B cannot create duplicate "food" (case insensitive) for themselves
        mockMvc.perform(post("/api/categories")
                        .with(user("sub-user-b"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"food\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void unassignedLegacyRecordsAreNeverExposedToRandomUsers() throws Exception {
        // Insert legacy unassigned records (userId = null)
        categoryRepository.save(new Category("Old Legacy Cat", null));
        expenseRepository.save(new Expense("Old Legacy Exp", new BigDecimal("50.00"), "Old Legacy Cat", LocalDate.now(), "Legacy", null));

        // Random authenticated user logs in
        mockMvc.perform(get("/api/expenses").with(user("random-user-sub")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(0)));

        // Unauthorized user attempts claiming legacy data -> Forbidden
        mockMvc.perform(post("/api/auth/claim-legacy")
                        .with(user("random-user-sub"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        // Authorized owner claims legacy data
        mockMvc.perform(post("/api/auth/claim-legacy")
                        .with(user("authorized-owner-sub"))
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true));

        // Now authorized owner CAN see the migrated expense
        mockMvc.perform(get("/api/expenses").with(user("authorized-owner-sub")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].title").value("Old Legacy Exp"));

        // Delete the expense
        Expense exp = expenseRepository.findAll().get(0);
        mockMvc.perform(delete("/api/expenses/" + exp.getId())
                        .with(user("authorized-owner-sub"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        // Now authorized owner CAN delete the category
        Category cat = categoryRepository.findByNameIgnoreCaseAndUserId("Old Legacy Cat", "authorized-owner-sub").orElseThrow();
        mockMvc.perform(delete("/api/categories/" + cat.getId())
                        .with(user("authorized-owner-sub"))
                        .with(csrf()))
                .andExpect(status().isNoContent());
    }
}
