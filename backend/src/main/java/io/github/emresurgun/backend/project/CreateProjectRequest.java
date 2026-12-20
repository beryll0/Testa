package io.github.emresurgun.backend.project;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Defines the JSON fields accepted when a signed-in user creates a project; read by ProjectController.
 */
public record CreateProjectRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 2000) String description,
        @Size(max = 20) String status
) {
}
