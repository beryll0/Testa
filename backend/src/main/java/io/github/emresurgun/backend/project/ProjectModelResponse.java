package io.github.emresurgun.backend.project;

import io.github.emresurgun.backend.epic.EpicResponse;
import io.github.emresurgun.backend.membership.ProjectMemberResponse;
import io.github.emresurgun.backend.requirement.RequirementResponse;
import io.github.emresurgun.backend.sprint.SprintResponse;
import io.github.emresurgun.backend.testcase.TestScenarioResponse;
import io.github.emresurgun.backend.testcase.UnitTestResponse;

import java.util.List;

/**
 * Aggregates project hierarchy, membership, and automated-test metadata for the frontend.
 * Legacy manual test and execution collections remain empty until runner integration is implemented.
 */
public record ProjectModelResponse(
        List<SprintResponse> sprints,
        List<EpicResponse> epics,
        List<RequirementResponse> reqs,
        List<Object> tcs,
        List<Object> steps,
        List<Object> runs,
        List<Object> results,
        List<ProjectMemberResponse> members,
        List<TestScenarioResponse> testScenarios,
        List<UnitTestResponse> unitTests
) {
}
