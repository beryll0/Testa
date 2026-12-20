package io.github.emresurgun.backend.project;

/**
 * Returns a project and the requesting user's effective project role; consumed by the frontend project selector.
 */
public record ProjectSummaryResponse(
        Long id,
        String name,
        String description,
        String status,
        String role
) {
}
