package io.github.emresurgun.backend.project;

import io.github.emresurgun.backend.epic.EpicResponse;
import io.github.emresurgun.backend.membership.ProjectMemberResponse;
import io.github.emresurgun.backend.requirement.RequirementResponse;
import io.github.emresurgun.backend.sprint.SprintResponse;

import java.util.List;

/**
 * Aggregates project, sprint, epic, and membership data in the shape consumed by the frontend.
 * Test case and execution collections remain empty until those backend domains are implemented.
 */
public record ProjectModelResponse(
        List<SprintResponse> sprints,
        List<EpicResponse> epics,
        List<RequirementResponse> reqs,
        List<Object> tcs,
        List<Object> steps,
        List<Object> runs,
        List<Object> results,
        List<ProjectMemberResponse> members
) {
}
