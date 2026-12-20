package io.github.emresurgun.backend.project;

import io.github.emresurgun.backend.membership.ProjectMembership;
import io.github.emresurgun.backend.epic.EpicRepository;
import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.membership.ProjectMembershipRepository;
import io.github.emresurgun.backend.requirement.RequirementRepository;
import io.github.emresurgun.backend.testcase.TestScenarioRepository;
import io.github.emresurgun.backend.testcase.UnitTestRepository;
import io.github.emresurgun.backend.testrun.TestRunRepository;
import io.github.emresurgun.backend.sprint.SprintRepository;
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
 * Creates, updates, and deletes projects and builds the signed-in user's project list; called by ProjectController.
 */
@Service
public class ProjectService {

    private static final String PROJECT_MANAGER = "Project Manager";
    private static final Set<String> PROJECT_STATUSES = Set.of("active", "on_hold", "archived");

    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final UserRepository userRepository;
    private final ProjectAccessService projectAccessService;
    private final SprintRepository sprintRepository;
    private final EpicRepository epicRepository;
    private final RequirementRepository requirementRepository;
    private final TestScenarioRepository testScenarioRepository;
    private final UnitTestRepository unitTestRepository;
    private final TestRunRepository testRunRepository;

    public ProjectService(
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            UserRepository userRepository,
            ProjectAccessService projectAccessService,
            SprintRepository sprintRepository,
            EpicRepository epicRepository,
            RequirementRepository requirementRepository,
            TestScenarioRepository testScenarioRepository,
            UnitTestRepository unitTestRepository,
            TestRunRepository testRunRepository
    ) {
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.userRepository = userRepository;
        this.projectAccessService = projectAccessService;
        this.sprintRepository = sprintRepository;
        this.epicRepository = epicRepository;
        this.requirementRepository = requirementRepository;
        this.testScenarioRepository = testScenarioRepository;
        this.unitTestRepository = unitTestRepository;
        this.testRunRepository = testRunRepository;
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

    @Transactional
    public void updateProject(Long projectId, CreateProjectRequest request, String actingEmail) {
        Project project = getProject(projectId);
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        if (request.status() == null || !PROJECT_STATUSES.contains(request.status())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown project status");
        }
        project.update(
                request.name().trim(),
                request.description() == null ? "" : request.description().trim(),
                request.status()
        );
    }

    @Transactional
    public void deleteProject(Long projectId, String actingEmail) {
        Project project = getProject(projectId);
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        if (testRunRepository.existsByProject_Id(projectId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This project has test-run history and cannot be deleted; archive it to preserve the results");
        }

        // Remove child rows from the leaves upward to preserve the required project hierarchy.
        unitTestRepository.detachAllFromProjectScenarios(projectId);
        testScenarioRepository.deleteAllByProject_Id(projectId);
        unitTestRepository.deleteAllByProject_Id(projectId);
        requirementRepository.deleteAllByEpic_Sprint_Project_Id(projectId);
        epicRepository.deleteAllBySprint_Project_Id(projectId);
        membershipRepository.deleteAllByProject_Id(projectId);
        sprintRepository.deleteAllByProject_Id(projectId);
        projectRepository.delete(project);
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
