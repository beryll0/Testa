package io.github.emresurgun.backend.membership;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Defines the user ID and project role accepted when adding a member; read by ProjectMembershipController.
 */
public record AddProjectMemberRequest(
        @NotNull @JsonProperty("user_id") Long userId,
        @NotBlank @Size(max = 30) String role
) {
}
