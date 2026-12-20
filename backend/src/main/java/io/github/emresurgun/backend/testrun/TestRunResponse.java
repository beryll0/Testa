package io.github.emresurgun.backend.testrun;

import java.time.Instant;
import java.util.List;

/** Presents a persisted run, its scenario context, timestamps, and per-test JUnit outcomes. */
public record TestRunResponse(Long id, Long projectId, Long scenarioId, String scenarioTitle,
                              Long requirementId, String requirementCode, String requirementTitle,
                              String runnerRevision,
                              String status, String buildError, Instant createdAt,
                              Instant startedAt, Instant finishedAt, Long durationMillis,
                              List<TestRunItemResponse> tests) {
    static TestRunResponse from(TestRun run, List<TestRunItem> items) {
        return new TestRunResponse(run.getId(), run.getProject().getId(),
                run.getScenario() == null ? null : run.getScenario().getId(),
                run.getScenario() == null ? null : run.getScenario().getTitle(),
                run.getRequirement() == null ? null : run.getRequirement().getId(),
                run.getRequirement() == null ? null : run.getRequirement().getCode(),
                run.getRequirement() == null ? null : run.getRequirement().getTitle(),
                run.getRunnerRevision(), run.getStatus(),
                run.getBuildError(), run.getCreatedAt(), run.getStartedAt(), run.getFinishedAt(),
                run.getDurationMillis(), items.stream().map(TestRunItemResponse::from).toList());
    }
}
