package com.forkan.expenses.security;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Value("${spring.security.oauth2.client.registration.google.client-id:}")
    private String googleClientId;

    private final AuthenticatedUserProvider userProvider;
    private final LegacyDataMigrationService migrationService;
    private final com.forkan.expenses.user.UserService userService;

    public AuthController(AuthenticatedUserProvider userProvider,
                          LegacyDataMigrationService migrationService,
                          com.forkan.expenses.user.UserService userService) {
        this.userProvider = userProvider;
        this.migrationService = migrationService;
        this.userService = userService;
    }

    @GetMapping("/me")
    public ResponseEntity<Map<String, Object>> getCurrentUser(HttpServletRequest request) {
        Map<String, Object> response = new LinkedHashMap<>();
        org.springframework.security.web.csrf.CsrfToken csrfToken =
                (org.springframework.security.web.csrf.CsrfToken) request.getAttribute(org.springframework.security.web.csrf.CsrfToken.class.getName());
        if (csrfToken != null) {
            response.put("csrfToken", csrfToken.getToken());
            response.put("csrfHeaderName", csrfToken.getHeaderName());
        }

        Optional<CurrentUser> userOpt = userProvider.getCurrentUser();

        if (userOpt.isEmpty()) {
            response.put("authenticated", false);
            return ResponseEntity.ok(response);
        }

        CurrentUser user = userOpt.get();
        response.put("authenticated", true);
        response.put("sub", user.sub());
        response.put("name", user.name());
        response.put("email", user.email());
        response.put("picture", user.picture());

        // Self-heal profile and legacy data for existing sessions
        if (user.sub() != null) {
            try {
                if (userService.findByGoogleSub(user.sub()).isEmpty()) {
                    userService.processOAuthLogin(user.sub(), user.email(), user.name(), user.picture(), true);
                }
            } catch (Exception ignored) { }

            try {
                if (migrationService != null && migrationService.shouldMigrate(user.sub(), user.email())) {
                    migrationService.migrateToUser(user.sub());
                }
            } catch (Exception ignored) { }

            try {
                if (migrationService != null) {
                    migrationService.seedDefaultCategoriesIfEmpty(user.sub());
                }
            } catch (Exception ignored) { }
        }

        userService.findByGoogleSub(user.sub()).ifPresent(dbUser -> {
            response.put("id", dbUser.getId());
            response.put("pictureUrl", dbUser.getPictureUrl());
            response.put("emailVerified", dbUser.getEmailVerified());
        });

        return ResponseEntity.ok(response);
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> getAuthStatus() {
        Map<String, Object> status = new LinkedHashMap<>();
        boolean isConfigured = googleClientId != null
                && !googleClientId.isBlank()
                && !googleClientId.contains("placeholder")
                && !googleClientId.contains("YOUR_GOOGLE_CLIENT_ID");
        status.put("googleConfigured", isConfigured);
        return ResponseEntity.ok(status);
    }

    @PostMapping("/dev-login")
    public ResponseEntity<Map<String, Object>> devLogin(HttpServletRequest request, HttpServletResponse response) {
        String devSub = "demo-sub-123";
        Map<String, Object> attributes = new LinkedHashMap<>();
        attributes.put("sub", devSub);
        attributes.put("name", "Demo User");
        attributes.put("email", "demo@example.com");
        attributes.put("picture", "https://ui-avatars.com/api/?name=Demo+User&background=0f766e&color=fff&size=128");

        OAuth2User principal = new DefaultOAuth2User(
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                attributes,
                "name"
        );

        OAuth2AuthenticationToken auth = new OAuth2AuthenticationToken(
                principal,
                List.of(new SimpleGrantedAuthority("ROLE_USER")),
                "google"
        );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);

        HttpSession session = request.getSession(true);
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY, context);

        // Register or update demo user in the database
        userService.processOAuthLogin(devSub, "demo@example.com", "Demo User", String.valueOf(attributes.get("picture")), true);

        // Seed default categories for demo user if they don't have any
        migrationService.seedDefaultCategoriesIfEmpty(devSub);

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("authenticated", true);
        result.put("sub", devSub);
        result.put("name", "Demo User");
        result.put("email", "demo@example.com");
        result.put("picture", attributes.get("picture"));
        return ResponseEntity.ok(result);
    }

    @PostMapping("/claim-legacy")
    public ResponseEntity<Map<String, Object>> claimLegacyData(@RequestBody(required = false) Map<String, String> body) {
        Optional<CurrentUser> userOpt = userProvider.getCurrentUser();
        if (userOpt.isEmpty()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("error", "Must be logged in to claim data"));
        }

        CurrentUser user = userOpt.get();
        String secretKey = body != null ? body.get("secretKey") : null;

        boolean authorized = migrationService.shouldMigrate(user.sub(), user.email())
                || (secretKey != null && migrationService.claimWithSecretKey(secretKey, user.sub()));

        if (!authorized) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("error", "Not authorized to claim legacy data. Set LEGACY_MIGRATION_OWNER_EMAIL or provide valid secret key."));
        }

        int migrated = migrationService.migrateToUser(user.sub());
        return ResponseEntity.ok(Map.of(
                "success", true,
                "migratedRecords", migrated,
                "claimedBy", user.sub()
        ));
    }
}
