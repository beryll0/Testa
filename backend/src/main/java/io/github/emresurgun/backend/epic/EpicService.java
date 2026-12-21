package io.github.emresurgun.backend.epic;

import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import io.github.emresurgun.backend.requirement.Requirement;
import io.github.emresurgun.backend.requirement.RequirementRepository;
import io.github.emresurgun.backend.testcase.TestScenarioRepository;
import io.github.emresurgun.backend.testcase.UnitTestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Validates epic dates and persists epic changes; called by EpicController. An epic's date range must
 * always cover the sprints that deliver its requirements.
 */
@Service
public class EpicService {

    private static final Pattern EPIC_CODE_PATTERN = Pattern.compile("EP-(\\d+)");

    private final EpicRepository epicRepository;
    private final ProjectRepository projectRepository;
    private final ProjectAccessService projectAccessService;
    private final RequirementRepository requirementRepository;
    private final TestScenarioRepository testScenarioRepository;
    private final UnitTestRepository unitTestRepository;

    public EpicService(
            EpicRepository epicRepository,
            ProjectRepository projectRepository,
            ProjectAccessService projectAccessService,
            RequirementRepository requirementRepository,
            TestScenarioRepository testScenarioRepository,
            UnitTestRepository unitTestRepository
    ) {
        this.epicRepository = epicRepository;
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
        return epicRepository.findAllByProject_IdOrderByCodeAsc(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public EpicResponse createEpic(Long projectId, EpicRequest request, String actingEmail) {
        Project project = getProject(projectId);
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        validateDates(request.startDate(), request.endDate());

        Epic epic = epicRepository.save(new Epic(
                project,
                nextCode(projectId),
                request.title().trim(),
                request.description() == null ? "" : request.description().trim(),
                request.startDate(),
                request.endDate()
        ));
        return toResponse(epic);
    }

    @Transactional
    public void updateEpic(Long epicId, EpicRequest request, String actingEmail) {
        Epic epic = getEpic(epicId);
        projectAccessService.requireManagerOrAdmin(epic.getProject().getId(), actingEmail);
        validateDates(request.startDate(), request.endDate());

        // Shrinking the range must not leave a sprint that already delivers one of its requirements outside it.
        for (Requirement requirement : requirementRepository.findAllByEpic_IdOrderByCodeAsc(epicId)) {
            if (requirement.getSprint() != null && !coversRange(request, requirement)) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "Sprint \"%s\" (%s to %s) delivers %s and would fall outside the epic's new dates".formatted(
                                requirement.getSprint().getName(),
                                requirement.getSprint().getStartDate(),
                                requirement.getSprint().getEndDate(),
                                requirement.getCode()
                        )
                );
            }
        }
        epic.update(
                request.title().trim(),
                request.description() == null ? "" : request.description().trim(),
                request.startDate(),
                request.endDate()
        );
    }

    @Transactional
    public void deleteEpic(Long epicId, String actingEmail) {
        Epic epic = getEpic(epicId);
        projectAccessService.requireManagerOrAdmin(epic.getProject().getId(), actingEmail);
        requirementRepository.findAllByEpic_IdOrderByCodeAsc(epicId).forEach(requirement -> {
            unitTestRepository.detachAllFromRequirement(requirement.getId());
            testScenarioRepository.deleteAllByRequirement_Id(requirement.getId());
        });
        requirementRepository.deleteAllByEpic_Id(epicId);
        epicRepository.delete(epic);
    }

    private boolean coversRange(EpicRequest request, Requirement requirement) {
        return !requirement.getSprint().getStartDate().isBefore(request.startDate())
                && !requirement.getSprint().getEndDate().isAfter(request.endDate());
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date cannot be before start date");
        }
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private Epic getEpic(Long epicId) {
        return epicRepository.findById(epicId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Epic not found"));
    }

    private String nextCode(Long projectId) {
        int max = epicRepository.findAllByProject_IdOrderByCodeAsc(projectId).stream()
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
                epic.getProject().getId(),
                epic.getCode(),
                epic.getTitle(),
                epic.getDescription(),
                epic.getStartDate(),
                epic.getEndDate()
        );
    }
}
