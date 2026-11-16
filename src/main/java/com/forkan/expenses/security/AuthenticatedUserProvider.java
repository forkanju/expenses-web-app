package com.forkan.expenses.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.authentication.AnonymousAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.core.oidc.user.OidcUser;
import org.springframework.security.oauth2.core.user.OAuth2User;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class AuthenticatedUserProvider {

    public Optional<CurrentUser> getCurrentUser() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth instanceof AnonymousAuthenticationToken) {
            return Optional.empty();
        }

        Object principal = auth.getPrincipal();
        if (principal instanceof OidcUser oidcUser) {
            String sub = oidcUser.getSubject();
            String email = oidcUser.getEmail() != null ? oidcUser.getEmail() : "";
            String name = oidcUser.getFullName() != null ? oidcUser.getFullName() : oidcUser.getName();
            String picture = oidcUser.getPicture();
            return Optional.of(new CurrentUser(sub, email, name, picture));
        } else if (principal instanceof OAuth2User oauth2User) {
            Object subAttr = oauth2User.getAttribute("sub");
            String sub = subAttr != null ? subAttr.toString() : oauth2User.getName();

            Object emailAttr = oauth2User.getAttribute("email");
            String email = emailAttr != null ? emailAttr.toString() : "";

            Object nameAttr = oauth2User.getAttribute("name");
            String name = nameAttr != null ? nameAttr.toString() : sub;

            Object picAttr = oauth2User.getAttribute("picture");
            String picture = picAttr != null ? picAttr.toString() : null;

            return Optional.of(new CurrentUser(sub, email, name, picture));
        } else if (auth.getName() != null && !auth.getName().isBlank() && !"anonymousUser".equalsIgnoreCase(auth.getName())) {
            String sub = auth.getName();
            return Optional.of(new CurrentUser(sub, sub + "@example.com", sub, null));
        }

        return Optional.empty();
    }

    public String getCurrentUserSub() {
        return getCurrentUser()
                .map(CurrentUser::sub)
                .orElseThrow(() -> new AccessDeniedException("User is not authenticated."));
    }
}
