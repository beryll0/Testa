package io.github.emresurgun.backend.auth;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;

/**
 * Defines and validates the email and password sent to the login endpoint; deserialized by
 * AuthController.
 */

public record LoginRequest(
        @NotBlank @Email String email,
        @NotBlank String password
) {
}
