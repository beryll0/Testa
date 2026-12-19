package io.github.emresurgun.backend.membership;

import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import io.github.emresurgun.backend.user.User;
import io.github.emresurgun.backend.user.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Applies project membership roles, authorization, duplicate checks, and manager-preservation rules.
 * Called by ProjectMembershipController.
 */
@Service
public class ProjectMembershipService {

    private static final String PROJECT_MANAGER = "Project Manager";
    private static final Set<String> PROJECT_ROLES = Set.of(PROJECT_MANAGER, "Developer", "QA Analyst");

    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public ProjectMembershipService(
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            UserRepository userRepository
    ) {
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional(readOnly = true)
    public List<ProjectMemberResponse> getMembers(Long projectId, String actingEmail) {
        Project project = getProject(projectId);
        User actor = getActiveUser(actingEmail);
        if (!actor.isAdmin() && !membershipRepository.existsByProject_IdAndUser_Id(project.getId(), actor.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this project");
        }

        return membershipRepository.findAllByProject_IdAndUser_EnabledTrue(projectId).stream()
                .map(membership -> new ProjectMemberResponse(
                        membership.getUser().getId(),
                        membership.getUser().getName(),
                        membership.getRole()
                ))
                .toList();
    }

    @Transactional
    public void addMember(Long projectId, AddProjectMemberRequest request, String actingEmail) {
        Project project = getProject(projectId);
        User actor = getActiveUser(actingEmail);
        requireProjectManagerOrAdmin(project.getId(), actor);

        if (!PROJECT_ROLES.contains(request.role())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choose a valid project role");
        }

        User member = userRepository.findById(request.userId())
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Active user not found"));

        if (membershipRepository.existsByProject_IdAndUser_Id(projectId, member.getId())) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This user is already a project member");
        }

        membershipRepository.save(new ProjectMembership(project, member, request.role()));
    }

    @Transactional
    public void removeMember(Long projectId, Long userId, String actingEmail) {
        Project project = getProject(projectId);
        User actor = getActiveUser(actingEmail);
        requireProjectManagerOrAdmin(project.getId(), actor);

        if (actor.getId().equals(userId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot remove your own project membership");
        }

        ProjectMembership membership = membershipRepository.findByProject_IdAndUser_Id(projectId, userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project membership not found"));

        if (PROJECT_MANAGER.equals(membership.getRole())
                && membership.getUser().isEnabled()
                && membershipRepository.countByProject_IdAndRoleAndUser_EnabledTrue(projectId, PROJECT_MANAGER) <= 1) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A project must have at least one Project Manager");
        }

        membershipRepository.delete(membership);
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private User getActiveUser(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(normalizedEmail)
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Active user not found"));
    }

    private void requireProjectManagerOrAdmin(Long projectId, User actor) {
        if (actor.isAdmin()) {
            return;
        }

        ProjectMembership membership = membershipRepository.findByProject_IdAndUser_Id(projectId, actor.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN, "You are not a member of this project"));
        if (!PROJECT_MANAGER.equals(membership.getRole())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Only a Project Manager or admin can manage project members");
        }
    }
}
