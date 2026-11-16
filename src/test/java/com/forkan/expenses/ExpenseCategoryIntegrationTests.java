package com.forkan.expenses;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:expense-category-tests;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ExpenseCategoryIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void categoryNamesAreUniqueIgnoringCaseAndExpensesUseCanonicalNames() throws Exception {
        mockMvc.perform(post("/api/categories")
                        .with(user("integration-user"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Food\"}"))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/categories")
                        .with(user("integration-user"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"food\"}"))
                .andExpect(status().isConflict());

        mockMvc.perform(post("/api/expenses")
                        .with(user("integration-user"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"title\":\"Groceries\",\"amount\":\"42.50\",\"category\":\"food\",\"expenseDate\":\"2026-11-15\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.category").value("Food"));

        mockMvc.perform(get("/api/expenses")
                        .with(user("integration-user"))
                        .param("category", "FOOD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].category").value("Food"));
    }
}
