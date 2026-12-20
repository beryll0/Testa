package io.github.emresurgun.backend.epic;

import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import io.github.emresurgun.backend.requirement.RequirementRepository;
import io.github.emresurgun.backend.sprint.Sprint;
import io.github.emresurgun.backend.sprint.SprintRepository;
import io.github.emresurgun.backend.testcase.TestScenarioRepository;
import io.github.emresurgun.backend.testcase.UnitTestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates that epics belong to a sprint in their project and persists epic changes; called by EpicController.
 */
@Service
public class EpicService {

    private static final Pattern EPIC_CODE_PATTERN = Pattern.compile("EP-(\\d+)");

    private final EpicRepository epicRepository;
    private final SprintRepository sprintRepository;
    private final ProjectRepository projectRepository;
    private final ProjectAccessService projectAccessService;
    private final RequirementRepository requirementRepository;
    private final TestScenarioRepository testScenarioRepository;
    private final UnitTestRepository unitTestRepository;

    public EpicService(
            EpicRepository epicRepository,
            SprintRepository sprintRepository,
            ProjectRepository projectRepository,
            ProjectAccessService projectAccessService,
            RequirementRepository requirementRepository,
            TestScenarioRepository testScenarioRepository,
            UnitTestRepository unitTestRepository
    ) {
        this.epicRepository = epicRepository;
        this.sprintRepository = sprintRepository;
        this.projectRepository = projectRepository;
        this.projectAccessService = projectAccessService;
        this.requirementRepository = requirementRepository;
        this.testScenarioRepository = testScenarioRepository;
        this.unitTestRepository = unitTestRepository;
    }

    @Transactional(readOnly = true)
    public List<EpicResponse> getProjectEpics(Long projectId, String actingEmail) {
        getProject(projectId);
        projectAccessService.requireMemberOrAdmin(projectId, actingEmail);
        return epicRepository.findAllBySprint_Project_IdOrderByCodeAsc(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EpicResponse createEpic(Long projectId, EpicRequest request, String actingEmail) {
        getProject(projectId);
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        Sprint sprint = getSprintInProject(request.sprintId(), projectId);
        String epicCode = nextCode(projectId);

        Epic epic = epicRepository.save(new Epic(
                sprint,
                epicCode,
                request.title().trim(),
                request.description() == null ? "" : request.description().trim()
        ));
        return toResponse(epic);
    }

    @Transactional
    public void updateEpic(Long epicId, EpicRequest request, String actingEmail) {
        Epic epic = getEpic(epicId);
        Long projectId = epic.getSprint().getProject().getId();
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        Sprint targetSprint = getSprintInProject(request.sprintId(), projectId);
        epic.update(
                targetSprint,
                request.title().trim(),
                request.description() == null ? "" : request.description().trim()
        );
    }

    @Transactional
    public void deleteEpic(Long epicId, String actingEmail) {
        Epic epic = getEpic(epicId);
        projectAccessService.requireManagerOrAdmin(epic.getSprint().getProject().getId(), actingEmail);
        requirementRepository.findAllByEpic_IdOrderByCodeAsc(epicId).forEach(requirement -> {
            unitTestRepository.detachAllFromRequirement(requirement.getId());
            testScenarioRepository.deleteAllByRequirement_Id(requirement.getId());
        });
        requirementRepository.deleteAllByEpic_Id(epicId);
        epicRepository.delete(epic);
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private Sprint getSprintInProject(Long sprintId, Long projectId) {
        Sprint sprint = sprintRepository.findById(sprintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sprint not found"));
        if (!sprint.getProject().getId().equals(projectId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Sprint belongs to another project");
        }
        return sprint;
    }

    private Epic getEpic(Long epicId) {
        return epicRepository.findById(epicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Epic not found"));
    }

    private String nextCode(Long projectId) {
        int max = epicRepository.findAllBySprint_Project_IdOrderByCodeAsc(projectId).stream()
                .map(Epic::getCode)
                .map(EPIC_CODE_PATTERN::matcher)
                .filter(Matcher::matches)
                .mapToInt(matcher -> Integer.parseInt(matcher.group(1)))
                .max()
                .orElse(0);
        return "EP-%02d".formatted(max + 1);
    }

    private EpicResponse toResponse(Epic epic) {
        return new EpicResponse(
                epic.getId(),
                epic.getSprint().getProject().getId(),
                epic.getSprint().getId(),
                epic.getCode(),
                epic.getTitle(),
                epic.getDescription()
        );
    }
}
