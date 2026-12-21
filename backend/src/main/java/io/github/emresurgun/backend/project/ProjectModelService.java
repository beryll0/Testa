package io.github.emresurgun.backend.project;

import io.github.emresurgun.backend.epic.Epic;
import io.github.emresurgun.backend.epic.EpicRepository;
import io.github.emresurgun.backend.epic.EpicResponse;
import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.membership.ProjectMemberResponse;
import io.github.emresurgun.backend.membership.ProjectMembershipRepository;
import io.github.emresurgun.backend.requirement.RequirementRepository;
import io.github.emresurgun.backend.requirement.RequirementResponse;
import io.github.emresurgun.backend.sprint.SprintRepository;
import io.github.emresurgun.backend.sprint.SprintResponse;
import io.github.emresurgun.backend.testcase.TestScenarioRepository;
import io.github.emresurgun.backend.testcase.TestScenarioResponse;
import io.github.emresurgun.backend.testcase.UnitTestRepository;
import io.github.emresurgun.backend.testrun.UnitTestOutcomes;
import io.github.emresurgun.backend.testcase.UnitTestResponse;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;

/**
 * Assembles the project overview payload from persisted project, sprint, epic, and membership data.
 * Called by ProjectController.
 */
@Service
public class ProjectModelService {

    private final ProjectRepository projectRepository;
    private final SprintRepository sprintRepository;
    private final EpicRepository epicRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final RequirementRepository requirementRepository;
    private final ProjectAccessService projectAccessService;
    private final TestScenarioRepository testScenarioRepository;
    private final UnitTestRepository unitTestRepository;
    private final UnitTestOutcomes unitTestOutcomes;

    public ProjectModelService(
            ProjectRepository projectRepository,
            SprintRepository sprintRepository,
            EpicRepository epicRepository,
            ProjectMembershipRepository membershipRepository,
            RequirementRepository requirementRepository,
            ProjectAccessService projectAccessService,
            TestScenarioRepository testScenarioRepository,
            UnitTestRepository unitTestRepository,
            UnitTestOutcomes unitTestOutcomes
    ) {
        this.projectRepository = projectRepository;
        this.sprintRepository = sprintRepository;
        this.epicRepository = epicRepository;
        this.membershipRepository = membershipRepository;
        this.requirementRepository = requirementRepository;
        this.projectAccessService = projectAccessService;
        this.testScenarioRepository = testScenarioRepository;
        this.unitTestRepository = unitTestRepository;
        this.unitTestOutcomes = unitTestOutcomes;
    }

    @Transactional(readOnly = true)
    public ProjectModelResponse getProjectModel(Long projectId, String actingEmail) {
        projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        projectAccessService.requireMemberOrAdmin(projectId, actingEmail);

        List<SprintResponse> sprints = sprintRepository.findAllByProject_IdOrderByStartDateAsc(projectId).stream()
                .map(sprint -> new SprintResponse(
                        sprint.getId(), sprint.getProject().getId(), sprint.getName(), sprint.getGoal(),
                        sprint.getStartDate(), sprint.getEndDate(), sprint.getStatus()
                ))
                .toList();
        List<EpicResponse> epics = epicRepository.findAllByProject_IdOrderByCodeAsc(projectId).stream()
                .map(this::toEpicResponse)
                .toList();
        List<ProjectMemberResponse> members = membershipRepository.findAllByProject_IdAndUser_EnabledTrueOrderByIdAsc(projectId).stream()
                .map(membership -> new ProjectMemberResponse(
                        membership.getUser().getId(), membership.getUser().getName(), membership.getRole()
                ))
                .toList();
        List<RequirementResponse> requirements = requirementRepository
                .findAllByEpic_Project_IdOrderByCodeAsc(projectId).stream()
                .map(requirement -> new RequirementResponse(
                        requirement.getId(),
                        requirement.getEpic().getId(),
                        requirement.getSprint() == null ? null : requirement.getSprint().getId(),
                        requirement.getCode(),
                        requirement.getTitle(),
                        requirement.getDescription(),
                        requirement.getPriority(),
                        requirement.getCriteria()
                ))
                .toList();
        Map<Long, String> outcomes = unitTestOutcomes.forProject(projectId);
        List<TestScenarioResponse> testScenarios = testScenarioRepository.findAllByProject_IdOrderByIdAsc(projectId).stream()
                .map(scenario -> TestScenarioResponse.from(
                        scenario,
                        unitTestRepository.findAllByScenario_IdOrderByIdAsc(scenario.getId()),
                        outcomes
                ))
                .toList();
        List<UnitTestResponse> unitTests = unitTestRepository.findAllByProject_IdOrderByIdAsc(projectId).stream()
                .map(test -> UnitTestResponse.from(test, outcomes))
                .toList();

        return new ProjectModelResponse(
                sprints, epics, requirements, List.of(), List.of(), List.of(), List.of(), members, testScenarios, unitTests
        );
    }

    private EpicResponse toEpicResponse(Epic epic) {
        return new EpicResponse(
                epic.getId(),
                epic.getProject().getId(),
                epic.getCode(),
                epic.getTitle(),
                epic.getDescription(),
                epic.getStartDate(),
                epic.getEndDate()
        );
    }
}
