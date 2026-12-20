package io.github.emresurgun.backend.user;

import java.util.List;

/**
 * Defines the account-management list response, including activation and project-role details.
 */
public record AdminUserResponse(
        Long id,
        String name,
        String email,
        boolean active,
        boolean systemAccount,
        List<ProjectRole> projects
) {
    /**
     * Describes one project membership shown beside a user in the admin page.
     */
    public record ProjectRole(Long id, String name, String role) {
    }
}
