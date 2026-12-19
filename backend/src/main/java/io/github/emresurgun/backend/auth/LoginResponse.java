package io.github.emresurgun.backend.auth;

/**
 * Defines the user identifier returned after login or session lookup; serialized by AuthController for
 * the frontend.
 */

public record LoginResponse(Long id) {
}
