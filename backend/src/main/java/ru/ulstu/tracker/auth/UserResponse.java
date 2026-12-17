package ru.ulstu.tracker.auth;

public record UserResponse(Long id, String email, String name) {

    public static UserResponse from(AppUser user) {
        return new UserResponse(user.getId(), user.getEmail(), user.getName());
    }
}
