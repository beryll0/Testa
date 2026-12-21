package io.github.emresurgun.backend.sprint;

import io.github.emresurgun.backend.epic.Epic;
import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import io.github.emresurgun.backend.requirement.Requirement;
import io.github.emresurgun.backend.requirement.RequirementRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

/**
 * Validates sprint lifecycle rules and persists project-scoped sprints; called by SprintController.
 */
@Service
public class SprintService {

    private static final Set<String> SPRINT_STATUSES = Set.of("planned", "active", "completed");

    private final SprintRepository sprintRepository;
    private final ProjectRepository projectRepository;
    private final RequirementRepository requirementRepository;
    private final ProjectAccessService projectAccessService;

    public SprintService(
            SprintRepository sprintRepository,
            ProjectRepository projectRepository,
            RequirementRepository requirementRepository,
            ProjectAccessService projectAccessService
    ) {
        this.sprintRepository = sprintRepository;
        this.projectRepository = projectRepository;
        this.requirementRepository = requirementRepository;
        this.projectAccessService = projectAccessService;
    }

    @Transactional(readOnly = true)
    public List<SprintResponse> getProjectSprints(Long projectId, String actingEmail) {
        getProject(projectId);
        projectAccessService.requireMemberOrAdmin(projectId, actingEmail);
        return sprintRepository.findAllByProject_IdOrderByStartDateAsc(projectId).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public SprintResponse createSprint(Long projectId, SprintRequest request, String actingEmail) {
        Project project = getProject(projectId);
        projectAccessService.requireManagerOrAdmin(projectId, actingEmail);
        String status = normalizeStatus(request.status(), "planned");
        validateDates(request.startDate(), request.endDate());

        Sprint sprint = sprintRepository.save(new Sprint(
                project,
                request.name().trim(),
                request.goal() == null ? "" : request.goal().trim(),
                request.startDate(),
                request.endDate(),
                status
        ));
        return toResponse(sprint);
    }

    @Transactional
    public void updateSprint(Long sprintId, SprintRequest request, String actingEmail) {
        Sprint sprint = getSprint(sprintId);
        projectAccessService.requireManagerOrAdmin(sprint.getProject().getId(), actingEmail);
        String status = normalizeStatus(request.status(), sprint.getStatus());
        validateDates(request.startDate(), request.endDate());
        // The sprint must stay inside the date range of every epic whose requirements it delivers.
        for (Requirement requirement : requirementRepository.findAllBySprint_IdOrderByCodeAsc(sprintId)) {
            Epic epic = requirement.getEpic();
            if (!epic.covers(request.startDate(), request.endDate())) {
                throw new ResponseStatusException(
                        HttpStatus.CONFLICT,
                        "%s belongs to epic %s (%s to %s); the sprint dates must stay inside the epic's dates".formatted(
                                requirement.getCode(), epic.getCode(), epic.getStartDate(), epic.getEndDate()
                        )
                );
            }
        }
        sprint.update(
                request.name().trim(),
                request.goal() == null ? "" : request.goal().trim(),
                request.startDate(),
                request.endDate(),
                status
        );
    }

    @Transactional
    public void deleteSprint(Long sprintId, String actingEmail) {
        Sprint sprint = getSprint(sprintId);
        projectAccessService.requireManagerOrAdmin(sprint.getProject().getId(), actingEmail);
        if (requirementRepository.existsBySprint_Id(sprintId)) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Move the sprint's requirements to another sprint or remove them from it before deleting this sprint"
            );
        }
        sprintRepository.delete(sprint);
    }

    private Project getProject(Long projectId) {
        return projectRepository.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private Sprint getSprint(Long sprintId) {
        return sprintRepository.findById(sprintId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Sprint not found"));
    }

    private String normalizeStatus(String status, String defaultStatus) {
        String normalizedStatus = status == null || status.isBlank() ? defaultStatus : status;
        if (!SPRINT_STATUSES.contains(normalizedStatus)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unknown sprint status");
        }
        return normalizedStatus;
    }

    private void validateDates(LocalDate startDate, LocalDate endDate) {
        if (endDate.isBefore(startDate)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "End date cannot be before start date");
        }
    }

    private SprintResponse toResponse(Sprint sprint) {
        return new SprintResponse(
                sprint.getId(),
                sprint.getProject().getId(),
                sprint.getName(),
                sprint.getGoal(),
                sprint.getStartDate(),
                sprint.getEndDate(),
                sprint.getStatus()
        );
    }
}
