package com.forkan.expenses.security;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "spring.datasource.url=jdbc:h2:mem:security-tests;DB_CLOSE_DELAY=-1")
@AutoConfigureMockMvc
class SecurityIntegrationTests {

    @Autowired
    private MockMvc mockMvc;

    private MockHttpSession createAuthenticatedSession() throws Exception {
        MvcResult loginResult = mockMvc.perform(post("/api/auth/dev-login"))
                .andExpect(status().isOk())
                .andReturn();
        return (MockHttpSession) loginResult.getRequest().getSession(false);
    }

    @Test
    void unauthenticatedUserStatusIsFalse() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(false));
    }

    @Test
    void authStatusEndpointReturnsConfigState() throws Exception {
        mockMvc.perform(get("/api/auth/status"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.googleConfigured").exists());
    }

    @Test
    void unauthenticatedApiAccessIsUnauthorized() throws Exception {
        mockMvc.perform(get("/api/expenses"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedApiCategoriesReturns401() throws Exception {
        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void unauthenticatedRootRedirectsToLoginLocally() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", Matchers.endsWith("/login")));
    }

    @Test
    void unauthenticatedRootRedirectsToLoginWithHttpsForwardedHeaders() throws Exception {
        mockMvc.perform(get("/")
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "expenses-web-app.onrender.com")
                        .header("X-Forwarded-Port", "443"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", Matchers.containsString("expenses-web-app.onrender.com/login")));
    }

    @Test
    void unauthenticatedLoginEndpointDisplaysLoginPage() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Sign In")));
    }

    @Test
    void unauthenticatedLoginHtmlRedirectsToLogin() throws Exception {
        mockMvc.perform(get("/login.html"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", Matchers.endsWith("/login")));
    }

    @Test
    void authenticatedRootDisplaysHomePage() throws Exception {
        MockHttpSession session = createAuthenticatedSession();

        mockMvc.perform(get("/").session(session))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("Expense Tracker")));
    }

    @Test
    void authenticatedUserAccessingLoginRedirectsToRootLocally() throws Exception {
        MockHttpSession session = createAuthenticatedSession();

        mockMvc.perform(get("/login").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", Matchers.endsWith("/")));
    }

    @Test
    void authenticatedUserAccessingLoginRedirectsToRootWithHttpsForwardedHeaders() throws Exception {
        MockHttpSession session = createAuthenticatedSession();

        mockMvc.perform(get("/login")
                        .session(session)
                        .header("X-Forwarded-Proto", "https")
                        .header("X-Forwarded-Host", "expenses-web-app.onrender.com")
                        .header("X-Forwarded-Port", "443"))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", Matchers.containsString("expenses-web-app.onrender.com/")));
    }

    @Test
    void authenticatedUserAccessingLoginHtmlRedirectsToRoot() throws Exception {
        MockHttpSession session = createAuthenticatedSession();

        mockMvc.perform(get("/login.html").session(session))
                .andExpect(status().is3xxRedirection())
                .andExpect(header().string("Location", Matchers.endsWith("/")));
    }

    @Test
    void devLoginCreatesAuthenticatedSession() throws Exception {
        MockHttpSession session = createAuthenticatedSession();

        mockMvc.perform(get("/api/auth/me").session(session))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.authenticated").value(true))
                .andExpect(jsonPath("$.name").value("Demo User"));

        // Now /api/expenses should be accessible with this session
        mockMvc.perform(get("/api/expenses").session(session))
                .andExpect(status().isOk());
    }
}
