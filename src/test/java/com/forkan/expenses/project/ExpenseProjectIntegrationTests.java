package com.forkan.expenses.project;

import com.forkan.expenses.category.Category;
import com.forkan.expenses.category.CategoryRepository;
import com.forkan.expenses.common.DatabaseIndexMigrationRunner;
import com.forkan.expenses.expense.Expense;
import com.forkan.expenses.expense.ExpenseRepository;
import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.hamcrest.Matchers.hasSize;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.springframework.http.MediaType.APPLICATION_JSON;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:project-tests;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class ExpenseProjectIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private ExpenseProjectRepository projectRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private DatabaseIndexMigrationRunner migrationRunner;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void setUp() {
        expenseRepository.deleteAll();
        projectRepository.deleteAll();
        categoryRepository.deleteAll();
    }

    @Test
    void multipleProjectsInSingleMonthAndProjectWiseExpenseEntries() throws Exception {
        categoryRepository.save(new Category("Food", "user-p1"));
        categoryRepository.save(new Category("Utilities", "user-p1"));

        // Create 2 distinct projects under the same month (2026-12), including budget
        MvcResult p1Res = mockMvc.perform(post("/api/projects")
                        .with(user("user-p1"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Home\",\"projectMonth\":\"2026-12\",\"description\":\"Home expenses\",\"budget\":36100.00}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Home"))
                .andExpect(jsonPath("$.projectMonth").value("2026-12"))
                .andExpect(jsonPath("$.budget").value(36100.00))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andReturn();
        Number homeId = JsonPath.read(p1Res.getResponse().getContentAsString(), "$.id");

        MvcResult p2Res = mockMvc.perform(post("/api/projects")
                        .with(user("user-p1"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Office\",\"projectMonth\":\"2026-12\",\"description\":\"Office expenses\"}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.name").value("Office"))
                .andExpect(jsonPath("$.projectMonth").value("2026-12"))
                .andReturn();
        Number officeId = JsonPath.read(p2Res.getResponse().getContentAsString(), "$.id");

        // Duplicate name in same month -> 409 Conflict
        mockMvc.perform(post("/api/projects")
                        .with(user("user-p1"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"home\",\"projectMonth\":\"2026-12\"}"))
                .andExpect(status().isConflict());

        // Same name in a different month -> 201 Created
        mockMvc.perform(post("/api/projects")
                        .with(user("user-p1"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Home\",\"projectMonth\":\"2026-11\"}"))
                .andExpect(status().isCreated());

        // Add project-wise expenses
        mockMvc.perform(post("/api/expenses")
                        .with(user("user-p1"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"amount\":300.00,\"category\":\"Food\",\"expenseDate\":\"2026-12-05\",\"note\":\"Dinner\",\"projectId\":" + homeId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(homeId.longValue()))
                .andExpect(jsonPath("$.projectName").value("Home"))
                .andExpect(jsonPath("$.projectMonth").value("2026-12"));

        mockMvc.perform(post("/api/expenses")
                        .with(user("user-p1"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"amount\":1200.00,\"category\":\"Utilities\",\"expenseDate\":\"2026-12-06\",\"note\":\"Internet\",\"projectId\":" + officeId + "}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.projectId").value(officeId.longValue()))
                .andExpect(jsonPath("$.projectName").value("Office"));

        // Filter expenses by projectId
        mockMvc.perform(get("/api/expenses")
                        .with(user("user-p1"))
                        .param("projectId", String.valueOf(homeId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].note").value("Dinner"));

        // Summary filtered by projectId
        mockMvc.perform(get("/api/expenses/summary")
                        .with(user("user-p1"))
                        .param("projectId", String.valueOf(officeId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalAmount").value(1200.00))
                .andExpect(jsonPath("$.totalItems").value(1));

        // Filter projects by month returns both Dec projects with accurate counts & categoryCount
        mockMvc.perform(get("/api/projects")
                        .with(user("user-p1"))
                        .param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].categoryCount").value(1));

        // Close and reopen project
        mockMvc.perform(post("/api/projects/" + homeId + "/close")
                        .with(user("user-p1"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(post("/api/projects/" + homeId + "/reopen")
                        .with(user("user-p1"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        // Cannot delete active project (even before closing)
        mockMvc.perform(delete("/api/projects/" + homeId)
                        .with(user("user-p1"))
                        .with(csrf()))
                .andExpect(status().isConflict());

        // Another user cannot access or modify user-p1's project
        mockMvc.perform(put("/api/projects/" + homeId)
                        .with(user("user-p2"))
                        .with(csrf())
                        .contentType(APPLICATION_JSON)
                        .content("{\"name\":\"Hijack\",\"projectMonth\":\"2026-12\"}"))
                .andExpect(status().isNotFound());

        // Close project and verify another user still cannot delete it
        mockMvc.perform(post("/api/projects/" + homeId + "/close")
                        .with(user("user-p1"))
                        .with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CLOSED"));

        mockMvc.perform(delete("/api/projects/" + homeId)
                        .with(user("user-p2"))
                        .with(csrf()))
                .andExpect(status().isNotFound());

        // Owner can delete closed project (including its expenses), leaving other projects intact
        mockMvc.perform(delete("/api/projects/" + homeId)
                        .with(user("user-p1"))
                        .with(csrf()))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/projects")
                        .with(user("user-p1"))
                        .param("month", "2026-12"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].name").value("Office"));

        mockMvc.perform(get("/api/expenses")
                        .with(user("user-p1")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(1)))
                .andExpect(jsonPath("$[0].note").value("Internet"));
    }

    @Test
    void existingExpensesWithoutProjectArePreservedAndMigratedToMonthProjects() throws Exception {
        // Seed existing expenses across two different months with project_id = NULL
        Expense oct1 = expenseRepository.save(new Expense("Bus", new BigDecimal("50.00"), "Transportation", LocalDate.of(2026, 10, 5), "Bus fare", "user-mig"));
        Expense oct2 = expenseRepository.save(new Expense("Lunch", new BigDecimal("150.00"), "Food", LocalDate.of(2026, 10, 22), "Lunch", "user-mig"));
        Expense nov1 = expenseRepository.save(new Expense("Rent", new BigDecimal("5000.00"), "Housing", LocalDate.of(2026, 11, 10), "Nov Rent", "user-mig"));

        // Ensure project_id is null before migration
        Long nullCountBefore = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM expenses WHERE project_id IS NULL", Long.class);
        assertEquals(3L, nullCountBefore);

        // Run migration logic
        int migrated = migrationRunner.migrateExpensesWithoutProject();
        assertEquals(3, migrated);

        // Verify zero records were deleted and zero remain unassigned
        assertEquals(3L, expenseRepository.count());
        Long nullCountAfter = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM expenses WHERE project_id IS NULL", Long.class);
        assertEquals(0L, nullCountAfter);

        // Verify projects created for October 2026 and November 2026
        List<ExpenseProject> projects = projectRepository.findAllByUserIdOrderByProjectMonthDescNameAsc("user-mig");
        assertEquals(2, projects.size());
        assertEquals("2026-11", projects.get(0).getProjectMonth());
        assertEquals("November 2026", projects.get(0).getName());
        assertEquals("2026-10", projects.get(1).getProjectMonth());
        assertEquals("October 2026", projects.get(1).getName());

        // Verify each expense points to its corresponding month's project
        Expense reloadedOct1 = expenseRepository.findById(oct1.getId()).orElseThrow();
        Expense reloadedOct2 = expenseRepository.findById(oct2.getId()).orElseThrow();
        Expense reloadedNov1 = expenseRepository.findById(nov1.getId()).orElseThrow();

        assertNotNull(reloadedOct1.getProject());
        assertNotNull(reloadedOct2.getProject());
        assertNotNull(reloadedNov1.getProject());

        assertEquals(projects.get(1).getId(), reloadedOct1.getProject().getId());
        assertEquals(projects.get(1).getId(), reloadedOct2.getProject().getId());
        assertEquals(projects.get(0).getId(), reloadedNov1.getProject().getId());

        // Verify GET /api/projects returns accurate counts and totals for migrated projects
        mockMvc.perform(get("/api/projects").with(user("user-mig")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$", hasSize(2)))
                .andExpect(jsonPath("$[0].name").value("November 2026"))
                .andExpect(jsonPath("$[0].expenseCount").value(1))
                .andExpect(jsonPath("$[0].totalAmount").value(5000.00))
                .andExpect(jsonPath("$[1].name").value("October 2026"))
                .andExpect(jsonPath("$[1].expenseCount").value(2))
                .andExpect(jsonPath("$[1].totalAmount").value(200.00));
    }
}
