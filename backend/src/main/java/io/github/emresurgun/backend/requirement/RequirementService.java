package io.github.emresurgun.backend.requirement;

import io.github.emresurgun.backend.epic.Epic;
import io.github.emresurgun.backend.epic.EpicRepository;
import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import io.github.emresurgun.backend.sprint.Sprint;
import io.github.emresurgun.backend.sprint.SprintRepository;
import io.github.emresurgun.backend.testcase.TestScenarioRepository;
import io.github.emresurgun.backend.testcase.UnitTestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Enforces requirement hierarchy, sprint planning rules, project permissions, priority rules, and FR code generation;
 * called by RequirementController. A requirement may only join a sprint whose dates lie inside its epic's dates.
 */
@Service
public class RequirementService {

    private static final Pattern REQUIREMENT_CODE_PATTERN = Pattern.compile("FR-(\\d+)");
    private static final Set<String> PRIORITIES = Set.of("High", "Medium", "Low");

    private final RequirementRepository requirementRepository;
    private final EpicRepository epicRepository;
    private final SprintRepository sprintRepository;
    private final ProjectRepository projectRepository;
    private final ProjectAccessService projectAccessService;
    private final TestScenarioRepository testScenarioRepository;
    private final UnitTestRepository unitTestRepository;

    public RequirementService(
            RequirementRepository requirementRepository,
            EpicRepository epicRepository,
            SprintRepository sprintRepository,
            ProjectRepository projectRepository,
            ProjectAccessService projectAccessService,
            TestScenarioRepository testScenarioRepository,
            UnitTestRepository unitTestRepository
    ) {
        this.requirementRepository = requirementRepository;
        this.epicRepository = epicRepository;
        this.sprintRepository = sprintRepository;
        this.projectRepository = projectRepository;
        this.projectAccessService = projectAccessService;
        this.testScenarioRepository = testScenarioRepository;
        this.unitTestRepository = unitTestRepository;
    }

    @Transactional(readOnly = true)
    public List<RequirementResponse> getProjectRequirements(Long projectId, String actingEmail) {
        getProject(projectId);
        projectAccessService.requireMemberOrAdmin(projectId, actingEmail);
        return requirementRepository.findAllByEpic_Project_IdOrderByCodeAsc(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public RequirementResponse createRequirement(Long projectId, CreateRequirementRequest request, String actingEmail) {
        getProject(projectId);
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        Epic epic = getEpicInProject(request.epicId(), projectId);
        Sprint sprint = resolveSprint(request.sprintId(), epic, projectId);
        String priority = normalizePriority(request.priority(), "Medium");
        String code = nextCode(projectId);

        Requirement requirement = requirementRepository.save(new Requirement(
                epic,
                sprint,
                code,
                request.title().trim(),
                cleanOptional(request.description()),
                priority,
                cleanOptional(request.criteria())
        ));
        return toResponse(requirement);
    }

    @Transactional
    public void updateRequirement(Long requirementId, UpdateRequirementRequest request, String actingEmail) {
        Requirement requirement = getRequirement(requirementId);
        Long projectId = requirement.getEpic().getProject().getId();
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        Sprint sprint = resolveSprint(request.sprintId(), requirement.getEpic(), projectId);
        requirement.update(
                sprint,
                request.title().trim(),
                cleanOptional(request.description()),
                normalizePriority(request.priority(), requirement.getPriority()),
                cleanOptional(request.criteria())
        );
    }

    @Transactional
    public void deleteRequirement(Long requirementId, String actingEmail) {
        Requirement requirement = getRequirement(requirementId);
        Long projectId = requirement.getEpic().getProject().getId();
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        unitTestRepository.detachAllFromRequirement(requirementId);
        testScenarioRepository.deleteAllByRequirement_Id(requirementId);
        requirementRepository.delete(requirement);
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private Epic getEpicInProject(Long epicId, Long projectId) {
        Epic epic = epicRepository.findById(epicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Epic not found"));
        if (!epic.getProject().getId().equals(projectId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Epic belongs to another project");
        }
        return epic;
    }

    /** Returns the sprint to plan the requirement into, or null; it must share the project and sit inside the epic's dates. */
    private Sprint resolveSprint(Long sprintId, Epic epic, Long projectId) {
        if (sprintId == null) {
            return null;
        }
        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sprint not found"));
        if (!sprint.getProject().getId().equals(projectId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sprint belongs to another project");
        }
        if (!epic.covers(sprint)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Sprint dates (%s to %s) must be inside the epic's dates (%s to %s)".formatted(
                            sprint.getStartDate(), sprint.getEndDate(), epic.getStartDate(), epic.getEndDate()
                    )
            );
        }
        return sprint;
    }

    private Requirement getRequirement(Long requirementId) {
        return requirementRepository.findById(requirementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
    }

    private String nextCode(Long projectId) {
        int max = requirementRepository.findAllByEpic_Project_IdOrderByCodeAsc(projectId).stream()
                .map(Requirement::getCode)
                .map(REQUIREMENT_CODE_PATTERN::matcher)
                .filter(Matcher::matches)
                .mapToInt(matcher -> Integer.parseInt(matcher.group(1)))
                .max()
                .orElse(0);
        return "FR-%02d".formatted(max + 1);
    }

    private String normalizePriority(String priority, String defaultPriority) {
        String normalizedPriority = priority == null || priority.isBlank() ? defaultPriority : priority;
        if (!PRIORITIES.contains(normalizedPriority)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown requirement priority");
        }
        return normalizedPriority;
    }

    private String cleanOptional(String value) {
        return value == null ? "" : value.trim();
    }

    private RequirementResponse toResponse(Requirement requirement) {
        return new RequirementResponse(
                requirement.getId(),
                requirement.getEpic().getId(),
                requirement.getSprint() == null ? null : requirement.getSprint().getId(),
                requirement.getCode(),
                requirement.getTitle(),
                requirement.getDescription(),
                requirement.getPriority(),
                requirement.getCriteria()
        );
    }
}
