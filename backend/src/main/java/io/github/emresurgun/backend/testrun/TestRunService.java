package io.github.emresurgun.backend.testrun;

import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import io.github.emresurgun.backend.runner.TesterClient;
import io.github.emresurgun.backend.runner.TesterCatalogResponse;
import io.github.emresurgun.backend.runner.TesterExecutionResponse;
import io.github.emresurgun.backend.runner.TesterTestResult;
import io.github.emresurgun.backend.testcase.TestScenario;
import io.github.emresurgun.backend.testcase.TestScenarioRepository;
import io.github.emresurgun.backend.testcase.UnitTest;
import io.github.emresurgun.backend.testcase.UnitTestRepository;
import io.github.emresurgun.backend.requirement.Requirement;
import io.github.emresurgun.backend.requirement.RequirementRepository;
import io.github.emresurgun.backend.user.User;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Starts allow-listed JUnit executions and mirrors their automatically reported outcomes into Testa history. */
@Service
public class TestRunService {
    private final TestRunRepository runs;
    private final TestRunItemRepository items;
    private final ProjectRepository projects;
    private final UnitTestRepository unitTests;
    private final TestScenarioRepository scenarios;
    private final RequirementRepository requirements;
    private final ProjectAccessService access;
    private final TesterClient tester;

    public TestRunService(TestRunRepository runs, TestRunItemRepository items,
                          ProjectRepository projects, UnitTestRepository unitTests,
                          TestScenarioRepository scenarios, RequirementRepository requirements,
                          ProjectAccessService access,
                          TesterClient tester) {
        this.runs = runs;
        this.items = items;
        this.projects = projects;
        this.unitTests = unitTests;
        this.scenarios = scenarios;
        this.requirements = requirements;
        this.access = access;
        this.tester = tester;
    }

    @Transactional(noRollbackFor = ResponseStatusException.class)
    public TestRunResponse create(Long projectId, CreateTestRunRequest request, String email) {
        User user = access.requireExecutorOrAdmin(projectId, email);
        if (request == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a unit test, test scenario, or requirement");
        }
        long selectedScopes = java.util.stream.Stream.of(request.unitTestId(), request.scenarioId(), request.requirementId())
                .filter(java.util.Objects::nonNull).count();
        if (selectedScopes != 1) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select exactly one unit test, test scenario, or requirement");
        }
        Project project = projects.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        TestScenario scenario = null;
        Requirement requirement = null;
        List<UnitTest> selected;
        if (request.unitTestId() != null) {
            UnitTest selectedTest = unitTests.findById(request.unitTestId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit test not found"));
            if (!selectedTest.getProject().getId().equals(projectId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit test not found in this project");
            }
            selected = List.of(selectedTest);
        } else if (request.scenarioId() != null) {
            scenario = scenarios.findById(request.scenarioId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Test scenario not found"));
            if (!scenario.getProject().getId().equals(projectId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Test scenario not found in this project");
            }
            selected = unitTests.findAllByScenario_IdOrderByIdAsc(scenario.getId());
            if (selected.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY, "The scenario has no registered unit tests");
            }
        } else {
            requirement = requirements.findById(request.requirementId())
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
            if (!requirement.getEpic().getSprint().getProject().getId().equals(projectId)) {
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found in this project");
            }
            selected = scenarios.findAllByRequirement_IdOrderByIdAsc(requirement.getId()).stream()
                    .flatMap(item -> unitTests.findAllByScenario_IdOrderByIdAsc(item.getId()).stream())
                    .collect(Collectors.toMap(UnitTest::getId, Function.identity(), (first, ignored) -> first,
                            java.util.LinkedHashMap::new)).values().stream().toList();
            if (selected.isEmpty()) {
                throw new ResponseStatusException(HttpStatus.UNPROCESSABLE_ENTITY,
                        "The requirement has no unit tests in its test scenarios");
            }
        }

        TesterCatalogResponse catalog = tester.getCatalog();
        if (!"READY".equalsIgnoreCase(catalog.buildStatus())) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Demo runner build is not ready: " + clean(catalog.buildError()));
        }
        var availableIds = catalog.tests() == null ? java.util.Set.<String>of()
                : catalog.tests().stream().map(test -> test.testId()).collect(Collectors.toSet());
        if (selected.stream().anyMatch(test -> !availableIds.contains(test.getJunitId()))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "One or more selected unit tests are no longer available in the demo runner catalog");
        }

        TestRun run = runs.save(new TestRun(project, scenario, requirement, user));
        selected.forEach(test -> items.save(new TestRunItem(run, test)));
        try {
            var accepted = tester.startExecution("testa-run-" + run.getId() + "-" + UUID.randomUUID(),
                    selected.stream().map(UnitTest::getJunitId).toList());
            run.accepted(accepted.executionId(), normalizeStatus(accepted.status()), catalog.revision());
        } catch (ResponseStatusException exception) {
            run.failToStart(exception.getReason());
            throw exception;
        }
        return response(run);
    }

    @Transactional
    public List<TestRunResponse> list(Long projectId, String email) {
        access.requireMemberOrAdmin(projectId, email);
        return runs.findAllByProject_IdOrderByCreatedAtDesc(projectId).stream()
                .map(this::response).toList();
    }

    @Transactional
    public TestRunResponse get(Long id, String email) {
        TestRun run = getRun(id);
        access.requireMemberOrAdmin(run.getProject().getId(), email);
        return response(run);
    }

    private TestRunResponse response(TestRun run) {
        sync(run);
        return TestRunResponse.from(run, items.findAllByTestRun_IdOrderByIdAsc(run.getId()));
    }

    private void sync(TestRun run) {
        if (run.getRunnerExecutionId() == null || isTerminal(run.getStatus())) return;
        try {
            TesterExecutionResponse result = tester.getExecution(run.getRunnerExecutionId());
            String runStatus = normalizeStatus(result.status());
            if ("BUILD_FAILED".equalsIgnoreCase(result.buildStatus())) runStatus = "BUILD_FAILED";
            List<TestRunItem> stored = items.findAllByTestRun_IdOrderByIdAsc(run.getId());
            Map<String, TestRunItem> byJunitId = stored.stream().collect(Collectors.toMap(
                    item -> item.getUnitTest().getJunitId(), Function.identity(), (first, ignored) -> first));
            if (result.tests() != null) {
                for (TesterTestResult testResult : result.tests()) {
                    TestRunItem item = byJunitId.get(testResult.testId());
                    if (item != null) {
                        item.update(normalizeStatus(testResult.status()), testResult.durationMillis(),
                                testResult.message(), testResult.stackTrace());
                        items.save(item);
                    }
                }
            }
            if ("COMPLETED".equals(runStatus)) {
                boolean allReported = stored.stream().allMatch(item -> !"QUEUED".equals(item.getStatus()) && !"RUNNING".equals(item.getStatus()));
                if (!allReported) runStatus = "ERROR";
                else runStatus = stored.stream().anyMatch(item -> "FAILED".equals(item.getStatus())) ? "FAILED" : "PASSED";
            }
            run.updateFromRunner(runStatus, result.buildError(), result.startedAt(), result.finishedAt(), result.durationMillis());
        } catch (ResponseStatusException exception) {
            // A temporary runner outage should not erase a previously accepted execution; the next read can retry.
        }
    }

    private TestRun getRun(Long id) {
        return runs.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Test run not found"));
    }

    private static String normalizeStatus(String status) {
        if (status == null || status.isBlank()) return "ERROR";
        String value = status.trim().toUpperCase();
        return switch (value) {
            case "QUEUED", "RUNNING", "PASSED", "FAILED", "BUILD_FAILED", "ERROR", "SKIPPED" -> value;
            case "COMPLETED" -> "COMPLETED";
            default -> "ERROR";
        };
    }

    private static boolean isTerminal(String status) {
        return List.of("PASSED", "FAILED", "BUILD_FAILED", "ERROR").contains(status);
    }

    private static String clean(String value) { return value == null || value.isBlank() ? "Build failed" : value.trim(); }
}
