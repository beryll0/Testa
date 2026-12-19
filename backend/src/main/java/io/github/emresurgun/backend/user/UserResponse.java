package io.github.emresurgun.backend.user;

public record UserResponse(
        Long id,
        String name,
        String email,
        boolean admin,
        boolean systemAccount
) {
}
