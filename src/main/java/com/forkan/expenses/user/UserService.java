package com.forkan.expenses.user;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

@Service
public class UserService {

    private static final Logger log = LoggerFactory.getLogger(UserService.class);
    private final UserRepository userRepository;

    public UserService(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    @Transactional
    public User processOAuthLogin(String googleSub, String email, String name, String pictureUrl, Boolean emailVerified) {
        if (googleSub == null || googleSub.isBlank()) {
            throw new IllegalArgumentException("Google sub cannot be blank");
        }

        return userRepository.findByGoogleSub(googleSub)
                .map(existingUser -> {
                    log.info("Existing user logged in: ID={}, sub={}", existingUser.getId(), googleSub);
                    existingUser.updateLoginInfo(name, email, pictureUrl, emailVerified);
                    return userRepository.save(existingUser);
                })
                .orElseGet(() -> {
                    log.info("Registering first login for Google sub: {}", googleSub);
                    try {
                        User newUser = new User(googleSub, email, name, pictureUrl, emailVerified);
                        return userRepository.save(newUser);
                    } catch (Exception e) {
                        log.warn("Concurrent user creation caught: {}. Fetching existing user.", e.getMessage());
                        return userRepository.findByGoogleSub(googleSub)
                                .map(u -> {
                                    u.updateLoginInfo(name, email, pictureUrl, emailVerified);
                                    return userRepository.save(u);
                                })
                                .orElseThrow(() -> new RuntimeException("Could not find or save user for sub: " + googleSub, e));
                    }
                });
    }

    @Transactional(readOnly = true)
    public Optional<User> findByGoogleSub(String googleSub) {
        if (googleSub == null || googleSub.isBlank()) {
            return Optional.empty();
        }
        return userRepository.findByGoogleSub(googleSub);
    }

    @Transactional(readOnly = true)
    public Optional<User> findById(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return userRepository.findById(id);
    }
}
