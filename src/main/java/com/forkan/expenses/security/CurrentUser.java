package com.forkan.expenses.security;

public record CurrentUser(
        String sub,
        String email,
        String name,
        String picture
) {
}
