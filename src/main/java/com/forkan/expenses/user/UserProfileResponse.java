package com.forkan.expenses.user;

public record UserProfileResponse(
        Long id,
        String name,
        String email,
        String pictureUrl,
        boolean emailVerified
) {
    public static UserProfileResponse from(User user) {
        return new UserProfileResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.getPictureUrl(),
                user.getEmailVerified() != null && user.getEmailVerified()
        );
    }
}
