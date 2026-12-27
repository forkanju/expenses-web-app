package com.forkan.expenses.security;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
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
                .andExpect(jsonPath("$.authenticated").value(false))
                .andExpect(jsonPath("$.csrfToken").exists());
    }

    @Test
    void realCsrfHeaderAndCookieAllowsCategoryAndExpenseDelete() throws Exception {
        // 1. Login
        MvcResult loginResult = mockMvc.perform(post("/api/auth/dev-login"))
                .andExpect(status().isOk())
                .andReturn();
        MockHttpSession session = (MockHttpSession) loginResult.getRequest().getSession(false);
        jakarta.servlet.http.Cookie csrfCookie = loginResult.getResponse().getCookie("XSRF-TOKEN");
        if (csrfCookie == null) {
            MvcResult meResult = mockMvc.perform(get("/api/auth/me").session(session)).andReturn();
            csrfCookie = meResult.getResponse().getCookie("XSRF-TOKEN");
        }
        org.junit.jupiter.api.Assertions.assertNotNull(csrfCookie, "XSRF-TOKEN cookie must exist");
        String csrfToken = csrfCookie.getValue();

        MvcResult catRes = mockMvc.perform(post("/api/categories")
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType("application/json")
                        .content("{\"name\":\"Test Delete Cat\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        com.jayway.jsonpath.ReadContext ctx = com.jayway.jsonpath.JsonPath.parse(catRes.getResponse().getContentAsString());
        Number catId = ctx.read("$.id");

        // 3. Delete category
        mockMvc.perform(delete("/api/categories/" + catId)
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken))
                .andExpect(status().isNoContent());

        // 4. Create category & expense
        catRes = mockMvc.perform(post("/api/categories")
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType("application/json")
                        .content("{\"name\":\"Exp Cat\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        MvcResult expRes = mockMvc.perform(post("/api/expenses")
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken)
                        .contentType("application/json")
                        .content("{\"title\":\"Test Exp\",\"amount\":10,\"category\":\"Exp Cat\",\"expenseDate\":\"2026-11-16\"}"))
                .andExpect(status().isCreated())
                .andReturn();

        Number expId = com.jayway.jsonpath.JsonPath.parse(expRes.getResponse().getContentAsString()).read("$.id");

        // 5. Delete expense
        mockMvc.perform(delete("/api/expenses/" + expId)
                        .session(session)
                        .cookie(csrfCookie)
                        .header("X-XSRF-TOKEN", csrfToken))
                .andExpect(status().isNoContent());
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

    @Test
    void pwaAssetsArePubliclyAccessibleWithoutAuthentication() throws Exception {
        mockMvc.perform(get("/manifest.json"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.name").value("Finance Hub"))
                .andExpect(jsonPath("$.display").value("standalone"))
                .andExpect(jsonPath("$.start_url").value("/"))
                .andExpect(jsonPath("$.icons.length()").value(4));

        mockMvc.perform(get("/sw.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("finance-hub-pwa-v1")));

        mockMvc.perform(get("/pwa.js"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("serviceWorker")));

        mockMvc.perform(get("/offline.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(Matchers.containsString("You are offline")));

        mockMvc.perform(get("/icons/icon-192.png"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/icons/icon-512.png"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/icons/icon-maskable-192.png"))
                .andExpect(status().isOk());

        mockMvc.perform(get("/icons/apple-touch-icon.png"))
                .andExpect(status().isOk());
    }
}
