package com.forkan.expenses.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.core.io.ClassPathResource;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class LoginViewController {

    private final Resource loginResource = new ClassPathResource("static/login.html");
    private final Resource indexResource = new ClassPathResource("static/index.html");

    @GetMapping("/")
    public Object home(Authentication authentication) {
        // Unauthenticated access to "/" is intercepted by Spring Security and redirected to /login.
        // Authenticated access renders the Home Page.
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(indexResource);
    }

    @GetMapping("/index.html")
    public String indexHtml() {
        return "redirect:/";
    }

    @GetMapping("/login")
    public Object login(Authentication authentication) {
        if (isAuthenticated(authentication)) {
            return "redirect:/";
        }
        return ResponseEntity.ok()
                .contentType(MediaType.TEXT_HTML)
                .body(loginResource);
    }

    @GetMapping("/login.html")
    public String loginHtml(Authentication authentication, HttpServletRequest request) {
        if (isAuthenticated(authentication)) {
            return "redirect:/";
        }
        String query = request.getQueryString();
        return "redirect:/login" + (query != null && !query.isBlank() ? "?" + query : "");
    }

    private boolean isAuthenticated(Authentication authentication) {
        return authentication != null
                && authentication.isAuthenticated()
                && !(authentication instanceof AnonymousAuthenticationToken);
    }
}
