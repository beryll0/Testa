package io.github.emresurgun.backend.user;

/**
 * Defines the safe user data returned by account endpoints without exposing password hashes; consumed
 * by the frontend.
 */

public record UserResponse(
        Long id,
        String name,
        String email,
        boolean admin,
        boolean systemAccount
) {
}
