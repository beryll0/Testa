package io.github.emresurgun.backend.project;

import io.github.emresurgun.backend.membership.ProjectMembership;
import io.github.emresurgun.backend.membership.ProjectMembershipRepository;
import io.github.emresurgun.backend.user.User;
import io.github.emresurgun.backend.user.UserRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/**
 * Creates projects and builds the signed-in user's project list; called by ProjectController.
 */
@Service
public class ProjectService {

    private static final String PROJECT_MANAGER = "Project Manager";
    private static final Set<String> PROJECT_STATUSES = Set.of("active", "on_hold", "archived");

    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final UserRepository userRepository;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            UserRepository userRepository
    ) {
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public ProjectCreatedResponse createProject(CreateProjectRequest request, String actingEmail) {
        User creator = getActiveUser(actingEmail);
        String status = request.status() == null || request.status().isBlank() ? "active" : request.status();
        if (!PROJECT_STATUSES.contains(status)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown project status");
        }

        Project project = projectRepository.save(new Project(
                request.name().trim(),
                request.description() == null ? "" : request.description().trim(),
                status
        ));
        membershipRepository.save(new ProjectMembership(project, creator, PROJECT_MANAGER));
        return new ProjectCreatedResponse(project.getId());
    }

    @Transactional(readOnly = true)
    public List<ProjectSummaryResponse> getMyProjects(String actingEmail) {
        User user = getActiveUser(actingEmail);
        if (user.isAdmin()) {
            return projectRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                    .map(project -> toSummary(project, PROJECT_MANAGER))
                    .toList();
        }

        return membershipRepository.findAllByUser_IdAndUser_EnabledTrue(user.getId()).stream()
                .sorted((left, right) -> left.getProject().getId().compareTo(right.getProject().getId()))
                .map(membership -> toSummary(membership.getProject(), membership.getRole()))
                .toList();
    }

    private User getActiveUser(String email) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        return userRepository.findByEmail(normalizedEmail)
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Active user not found"));
    }

    private ProjectSummaryResponse toSummary(Project project, String role) {
        return new ProjectSummaryResponse(
                project.getId(),
                project.getName(),
                project.getDescription(),
                project.getStatus(),
                role
        );
    }
}
