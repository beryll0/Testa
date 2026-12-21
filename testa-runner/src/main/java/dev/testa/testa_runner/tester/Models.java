package dev.testa.testa_runner.tester;

import java.util.List;

public final class Models {

    private Models() {}

    public record TestEntry(
        String testId,
        String name,
        String description
    ) {}

    public record Catalog(
        String revision,
        String buildStatus,
        String buildError,
        List<TestEntry> tests
    ) {}

    public record Request(
        String requestId,
        List<String> testIds
    ) {}

    public record Accepted(
        String executionId,
        String status
    ) {}

    public record TestResult(
        String testId,
        String status,
        Long durationMillis,
        String message,
        String stackTrace
    ) {}

    public record Execution(
        String executionId,
        String status,
        String buildStatus,
        String buildError,
        String startedAt,
        String finishedAt,
        Long durationMillis,
        List<TestResult> tests,
        String revision
    ) {}

    public record Stored(
        String requestId,
        List<String> testIds,
        Execution execution
    ) {}
}