package com.forkan.expenses.security;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;

public class CsrfCookieFilter extends OncePerRequestFilter {

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain filterChain)
            throws ServletException, IOException {
        CsrfToken csrfToken = (CsrfToken) request.getAttribute(CsrfToken.class.getName());
        if (csrfToken != null) {
            // Render the token value to guarantee the cookie is written to the response
            String tokenValue = csrfToken.getToken();
            if (tokenValue != null && !tokenValue.isBlank()) {
                response.setHeader("X-CSRF-TOKEN", tokenValue);
            }
        }
        filterChain.doFilter(request, response);
    }
}
