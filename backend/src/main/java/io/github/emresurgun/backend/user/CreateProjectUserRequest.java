package io.github.emresurgun.backend.user;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Validates a new account and its required initial project membership from the admin user form.
 */
public record CreateProjectUserRequest(
        @NotBlank @Size(max = 120) String name,
        @NotBlank @Email @Size(max = 254) String email,
        @NotBlank @Size(min = 8, max = 72) String password,
        @NotNull @JsonProperty("project_id") Long projectId,
        @NotBlank @Pattern(regexp = "Project Manager|Developer|QA Analyst")
        @JsonProperty("project_role") String projectRole
) {
}
