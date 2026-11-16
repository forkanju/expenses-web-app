package com.forkan.expenses.security;

import com.forkan.expenses.user.UserService;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.security.web.authentication.SimpleUrlAuthenticationSuccessHandler;
import org.springframework.stereotype.Component;

import java.io.IOException;

@Component
public class OAuth2LoginSuccessHandler extends SimpleUrlAuthenticationSuccessHandler {

    private static final Logger log = LoggerFactory.getLogger(OAuth2LoginSuccessHandler.class);

    private final LegacyDataMigrationService migrationService;
    private final UserService userService;

    public OAuth2LoginSuccessHandler(LegacyDataMigrationService migrationService, UserService userService) {
        this.migrationService = migrationService;
        this.userService = userService;
        setDefaultTargetUrl("/");
        setAlwaysUseDefaultTargetUrl(true);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {

        String sub = null;
        String email = null;
        String name = null;
        String picture = null;
        Boolean emailVerified = true;

        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            sub = oidcUser.getSubject();
            email = oidcUser.getEmail();
            name = oidcUser.getFullName();
            picture = oidcUser.getPicture();
            if (oidcUser.getEmailVerified() != null) {
                emailVerified = oidcUser.getEmailVerified();
            }
        } else if (authentication.getPrincipal() instanceof OAuth2User oauth2User) {
            sub = oauth2User.getAttribute("sub") != null
                    ? String.valueOf(oauth2User.getAttribute("sub"))
                    : oauth2User.getName();
            email = oauth2User.getAttribute("email") != null
                    ? String.valueOf(oauth2User.getAttribute("email"))
                    : "";
            name = oauth2User.getAttribute("name") != null
                    ? String.valueOf(oauth2User.getAttribute("name"))
                    : "User";
            picture = oauth2User.getAttribute("picture") != null
                    ? String.valueOf(oauth2User.getAttribute("picture"))
                    : null;
            Object ev = oauth2User.getAttribute("email_verified");
            if (ev instanceof Boolean b) {
                emailVerified = b;
            }
        }

        if (sub != null) {
            log.info("User logged in via OAuth2: sub='{}', email='{}'", sub, email);

            // 1. Create or update local User record (first login vs repeated login)
            try {
                userService.processOAuthLogin(sub, email, name, picture, emailVerified);
            } catch (Exception e) {
                log.error("Error saving user profile during OAuth login for sub '{}': {}", sub, e.getMessage(), e);
            }

            // 2. Safely migrate legacy records if user matches designated owner
            try {
                if (migrationService.shouldMigrate(sub, email)) {
                    log.info("Authorized legacy migration matched for user sub='{}', email='{}'. Migrating data...", sub, email);
                    int migrated = migrationService.migrateToUser(sub);
                    log.info("Migrated {} legacy records to user '{}' ({})", migrated, sub, email);
                }
            } catch (Exception e) {
                log.error("Legacy migration error for user '{}': {}", sub, e.getMessage(), e);
            }

            // 3. Idempotently seed default categories if user has none
            try {
                migrationService.seedDefaultCategoriesIfEmpty(sub);
            } catch (Exception e) {
                log.warn("Default category seeding warning for user '{}': {}", sub, e.getMessage());
            }
        }

        super.onAuthenticationSuccess(request, response, authentication);
    }
}
