package com.forkan.expenses.security;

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

    public OAuth2LoginSuccessHandler(LegacyDataMigrationService migrationService) {
        this.migrationService = migrationService;
        setDefaultTargetUrl("/");
        setAlwaysUseDefaultTargetUrl(true);
    }

    @Override
    public void onAuthenticationSuccess(HttpServletRequest request, HttpServletResponse response, Authentication authentication)
            throws IOException, ServletException {

        String sub = null;
        String email = null;

        if (authentication.getPrincipal() instanceof OidcUser oidcUser) {
            sub = oidcUser.getSubject();
            email = oidcUser.getEmail();
        } else if (authentication.getPrincipal() instanceof OAuth2User oauth2User) {
            sub = oauth2User.getAttribute("sub") != null
                    ? String.valueOf(oauth2User.getAttribute("sub"))
                    : oauth2User.getName();
            email = oauth2User.getAttribute("email") != null
                    ? String.valueOf(oauth2User.getAttribute("email"))
                    : "";
        }

        if (sub != null) {
            log.info("User logged in via OAuth2: sub='{}', email='{}'", sub, email);
            try {
                if (migrationService.shouldMigrate(sub, email)) {
                    log.info("Authorized legacy migration matched for user sub='{}', email='{}'. Migrating data...", sub, email);
                    int migrated = migrationService.migrateToUser(sub);
                    log.info("Migrated {} legacy records to user '{}' ({})", migrated, sub, email);
                }
            } catch (Exception e) {
                log.error("Legacy migration error for user '{}': {}", sub, e.getMessage(), e);
            }

            try {
                migrationService.seedDefaultCategoriesIfEmpty(sub);
            } catch (Exception e) {
                log.warn("Default category seeding warning for user '{}': {}", sub, e.getMessage());
            }
        }

        super.onAuthenticationSuccess(request, response, authentication);
    }
}
