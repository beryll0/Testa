package io.github.emresurgun.backend.membership;

/**
 * Returns the user fields shown in a project's member list; serialized by ProjectMembershipController.
 */
public record ProjectMemberResponse(Long id, String name, String role) {
}
