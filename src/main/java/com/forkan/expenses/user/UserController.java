package com.forkan.expenses.user;

import com.forkan.expenses.security.AuthenticatedUserProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/users")
public class UserController {

    private final UserService userService;
    private final AuthenticatedUserProvider userProvider;

    public UserController(UserService userService, AuthenticatedUserProvider userProvider) {
        this.userService = userService;
        this.userProvider = userProvider;
    }

    @GetMapping("/me")
    public ResponseEntity<UserProfileResponse> getCurrentUserProfile() {
        String googleSub = userProvider.getCurrentUserSub();
        if (googleSub == null || googleSub.isBlank()) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        return userService.findByGoogleSub(googleSub)
                .map(user -> ResponseEntity.ok(UserProfileResponse.from(user)))
                .orElseGet(() -> {
                    // Fallback to currently authenticated in-memory details (e.g. dev-login / OIDC token)
                    return userProvider.getCurrentUser()
                            .map(cu -> {
                                User created = userService.processOAuthLogin(
                                        cu.sub(),
                                        cu.email(),
                                        cu.name(),
                                        cu.picture(),
                                        true
                                );
                                return ResponseEntity.ok(UserProfileResponse.from(created));
                            })
                            .orElseGet(() -> ResponseEntity.status(HttpStatus.UNAUTHORIZED).build());
                });
    }
}
