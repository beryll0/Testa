package io.github.emresurgun.backend.project;

/**
 * Returns the identifier of a newly created project; consumed by the frontend to select that project.
 */
public record ProjectCreatedResponse(Long id) {
}
