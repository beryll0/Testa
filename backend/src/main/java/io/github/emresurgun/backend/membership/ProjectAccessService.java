package io.github.emresurgun.backend.membership;

import io.github.emresurgun.backend.user.User;
import io.github.emresurgun.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.Locale;

/**
 * Centralizes project membership and admin authorization checks; used by project, sprint, epic, and membership services.
 */
@Service
public class ProjectAccessService {

    private static final String PROJECT_MANAGER = "Project Manager";

    private final ProjectMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public ProjectAccessService(ProjectMembershipRepository membershipRepository, UserRepository userRepository) {
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    public User requireMemberOrAdmin(Long projectId, String email) {
        User user = getActiveUser(email);
        if (!user.isAdmin() && !membershipRepository.existsByProject_IdAndUser_Id(projectId, user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this project");
        }
        return user;
    }

    public User requireManagerOrAdmin(Long projectId, String email) {
        User user = getActiveUser(email);
        if (user.isAdmin()) {
            return user;
        }

        ProjectMembership membership = membershipRepository.findByProject_IdAndUser_Id(projectId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this project"));
        if (!PROJECT_MANAGER.equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a Project Manager or admin can manage this project");
        }
        return user;
    }

    /** Allows project managers and QA analysts to author automated-test metadata. */
    public User requireAuthorOrAdmin(Long projectId, String email) {
        User user = getActiveUser(email);
        if (user.isAdmin()) {
            return user;
        }
        ProjectMembership membership = membershipRepository.findByProject_IdAndUser_Id(projectId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this project"));
        if (!"Project Manager".equals(membership.getRole()) && !"QA Analyst".equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a Project Manager, QA Analyst, or admin can author tests");
        }
        return user;
    }

    /** Allows project members with an execution role to request automated test runs. */
    public User requireExecutorOrAdmin(Long projectId, String email) {
        User user = getActiveUser(email);
        if (user.isAdmin()) {
            return user;
        }
        ProjectMembership membership = membershipRepository.findByProject_IdAndUser_Id(projectId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this project"));
        if (!"Project Manager".equals(membership.getRole()) && !"Developer".equals(membership.getRole())
                && !"QA Analyst".equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not allowed to run tests in this project");
        }
        return user;
    }

    private User getActiveUser(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(normalizedEmail)
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Active user not found"));
    }
}
