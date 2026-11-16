package com.forkan.expenses.user;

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
import org.springframework.mock.web.MockHttpSession;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:user-tests;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class UserIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private UserService userService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ExpenseRepository expenseRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @BeforeEach
    void setup() {
        expenseRepository.deleteAll();
        categoryRepository.deleteAll();
        userRepository.deleteAll();
    }

    private MockHttpSession createSession(String sub, String email, String name) {
        MockHttpSession session = new MockHttpSession();
        Map<String, Object> attrs = Map.of(
                "sub", sub,
                "email", email,
                "name", name,
                "picture", "https://photo.example.com/" + sub
        );
        var principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                attrs,
                "name"
        );
        OAuth2AuthenticationToken auth = new OAuth2AuthenticationToken(
                principal,
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                "google"
        );
        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);
        return session;
    }

    @Test
    void firstLoginCreatesUserRecord() {
        User user = userService.processOAuthLogin(
                "google-sub-101",
                "test@example.com",
                "Test User",
                "https://photo.com/101",
                true
        );

        assertThat(user.getId()).isNotNull();
        assertThat(user.getGoogleSub()).isEqualTo("google-sub-101");
        assertThat(user.getEmail()).isEqualTo("test@example.com");
        assertThat(user.getName()).isEqualTo("Test User");
        assertThat(user.getCreatedAt()).isNotNull();
        assertThat(user.getLastLoginAt()).isNotNull();
    }

    @Test
    void repeatedLoginFindsExistingUserAndUpdatesLastLogin() throws InterruptedException {
        User firstLogin = userService.processOAuthLogin(
                "google-sub-102",
                "repeat@example.com",
                "Initial Name",
                "https://photo.com/initial",
                true
        );
        Long userId = firstLogin.getId();
        LocalDateTime firstLoginTime = firstLogin.getLastLoginAt();

        Thread.sleep(50);

        User secondLogin = userService.processOAuthLogin(
                "google-sub-102",
                "repeat@example.com",
                "Updated Name",
                "https://photo.com/updated",
                true
        );

        assertThat(secondLogin.getId()).isEqualTo(userId);
        assertThat(secondLogin.getName()).isEqualTo("Updated Name");
        assertThat(secondLogin.getPictureUrl()).isEqualTo("https://photo.com/updated");
        assertThat(secondLogin.getLastLoginAt()).isAfterOrEqualTo(firstLoginTime);
        assertThat(userRepository.count()).isEqualTo(1);
    }

    @Test
    void getUsersMeUnauthenticatedReturns401() throws Exception {
        mockMvc.perform(get("/api/users/me"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void getUsersMeAuthenticatedReturnsProfile() throws Exception {
        userService.processOAuthLogin(
                "google-sub-profile",
                "profile@example.com",
                "Profile User",
                "https://photo.com/profile",
                true
        );

        MockHttpSession session = createSession("google-sub-profile", "profile@example.com", "Profile User");

        mockMvc.perform(get("/api/users/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").exists())
                .andExpect(jsonPath("$.name").value("Profile User"))
                .andExpect(jsonPath("$.email").value("profile@example.com"))
                .andExpect(jsonPath("$.pictureUrl").value("https://photo.com/profile"))
                .andExpect(jsonPath("$.emailVerified").value(true));
    }

    @Test
    void preventIDOROnExpensesCannotAccessOrModifyAnotherUsersExpense() throws Exception {
        // Setup User A and User B
        String userASub = "user-a-sub";
        String userBSub = "user-b-sub";

        categoryRepository.save(new Category("Groceries", userASub));
        categoryRepository.save(new Category("Groceries", userBSub));

        Expense userAExpense = expenseRepository.save(
                new Expense("Milk", new BigDecimal("4.50"), "Groceries", LocalDate.now(), "Store", userASub)
        );

        MockHttpSession sessionUserB = createSession(userBSub, "userb@example.com", "User B");

        // 1. User B tries to GET User A's expense -> 404 Not Found
        mockMvc.perform(get("/api/expenses/" + userAExpense.getId()).session(sessionUserB))
                .andExpect(status().isNotFound());

        // 2. User B tries to UPDATE User A's expense -> 404 Not Found
        String updatePayload = "{\"title\":\"Hacked Milk\",\"amount\":\"100.00\",\"category\":\"Groceries\",\"expenseDate\":\"2026-11-16\",\"note\":\"Hacked\"}";
        mockMvc.perform(put("/api/expenses/" + userAExpense.getId())
                        .session(sessionUserB)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(updatePayload))
                .andExpect(status().isNotFound());

        // 3. User B tries to DELETE User A's expense -> 404 Not Found
        mockMvc.perform(delete("/api/expenses/" + userAExpense.getId())
                        .session(sessionUserB)
                        .with(csrf()))
                .andExpect(status().isNotFound());

        // Verify User A's expense remains unchanged
        Expense stillExists = expenseRepository.findById(userAExpense.getId()).orElseThrow();
        assertThat(stillExists.getTitle()).isEqualTo("Milk");
        assertThat(stillExists.getAmount()).isEqualByComparingTo("4.50");
    }

    @Test
    void userCanDeleteTheirOwnExpenseWithCsrfCookieAndHeader() throws Exception {
        String userSub = "user-delete-test";
        categoryRepository.save(new Category("Groceries", userSub));
        Expense exp = expenseRepository.save(
                new Expense("Bread", new BigDecimal("2.50"), "Groceries", LocalDate.now(), "Bakery", userSub)
        );

        MockHttpSession session = createSession(userSub, "del@example.com", "Delete User");

        mockMvc.perform(delete("/api/expenses/" + exp.getId())
                        .session(session)
                        .cookie(new jakarta.servlet.http.Cookie("XSRF-TOKEN", "my-csrf-token"))
                        .header("X-XSRF-TOKEN", "my-csrf-token"))
                .andExpect(status().isNoContent());

        assertThat(expenseRepository.findById(exp.getId())).isEmpty();
    }

    @Test
    void categoryUniquenessIsPerUser() throws Exception {
        String userASub = "user-cat-a";
        String userBSub = "user-cat-b";

        MockHttpSession sessionA = createSession(userASub, "a@example.com", "User A");
        MockHttpSession sessionB = createSession(userBSub, "b@example.com", "User B");

        String payload = "{\"name\":\"Transport\"}";

        // User A creates "Transport"
        mockMvc.perform(post("/api/categories")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        // User B creates "Transport" with same name -> Succeeds!
        mockMvc.perform(post("/api/categories")
                        .session(sessionB)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        // User A tries to create duplicate "Transport" -> 409 Conflict
        mockMvc.perform(post("/api/categories")
                        .session(sessionA)
                        .with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict());
    }
}
