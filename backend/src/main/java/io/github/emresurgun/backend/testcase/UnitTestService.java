package io.github.emresurgun.backend.testcase;

import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import io.github.emresurgun.backend.runner.TesterCatalogTest;
import io.github.emresurgun.backend.runner.TesterClient;
import io.github.emresurgun.backend.testrun.TestRunItemRepository;
import io.github.emresurgun.backend.testrun.UnitTestOutcomes;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.List;
import java.util.Map;

/** Registers and manages project-scoped JUnit method metadata; called by UnitTestController. */
@Service
public class UnitTestService {
    private final UnitTestRepository unitTests;
    private final ProjectRepository projects;
    private final ProjectAccessService access;
    private final TesterClient testerClient;
    private final TestRunItemRepository runItems;
    private final UnitTestOutcomes outcomes;

    public UnitTestService(UnitTestRepository unitTests, ProjectRepository projects, ProjectAccessService access,
                           TesterClient testerClient, TestRunItemRepository runItems,
                           UnitTestOutcomes outcomes) {
        this.unitTests = unitTests;
        this.projects = projects;
        this.access = access;
        this.testerClient = testerClient;
        this.runItems = runItems;
        this.outcomes = outcomes;
    }

    @Transactional(readOnly = true)
    public List<UnitTestResponse> list(Long projectId, String email) {
        access.requireMemberOrAdmin(projectId, email);
        Map<Long, String> results = outcomes.forProject(projectId);
        return unitTests.findAllByProject_IdOrderByIdAsc(projectId).stream().map(test -> UnitTestResponse.from(test, results)).toList();
    }

    @Transactional
    public UnitTestResponse create(Long projectId, CreateUnitTestRequest request, String email) {
        access.requireAuthorOrAdmin(projectId, email);
        String junitId = request.junitId().trim();
        requireCatalogTest(junitId);
        if (unitTests.existsByProject_IdAndJunitId(projectId, junitId)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This JUnit method is already registered in the project");
        }
        Project project = projects.findById(projectId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        UnitTest saved = unitTests.save(new UnitTest(project, request.title().trim(), clean(request.description()), junitId));
        return UnitTestResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public UnitTestResponse get(Long id, String email) {
        UnitTest test = getTest(id);
        access.requireMemberOrAdmin(test.getProject().getId(), email);
        return UnitTestResponse.from(test, outcomes.forProject(test.getProject().getId()));
    }

    @Transactional
    public UnitTestResponse update(Long id, CreateUnitTestRequest request, String email) {
        UnitTest test = getTest(id);
        Long projectId = test.getProject().getId();
        access.requireAuthorOrAdmin(projectId, email);
        String junitId = request.junitId().trim();
        requireCatalogTest(junitId);
        if (unitTests.existsByProject_IdAndJunitIdAndIdNot(projectId, junitId, id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "This JUnit method is already registered in the project");
        }
        test.update(request.title().trim(), clean(request.description()), junitId);
        return UnitTestResponse.from(test, outcomes.forProject(projectId));
    }

    @Transactional
    public void delete(Long id, String email) {
        UnitTest test = getTest(id);
        access.requireAuthorOrAdmin(test.getProject().getId(), email);
        if (test.getScenario() != null) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Remove this unit test from its scenario before deleting it");
        }
        if (runItems.existsByUnitTest_Id(id)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A unit test with execution history cannot be deleted");
        }
        unitTests.delete(test);
    }

    private UnitTest getTest(Long id) {
        return unitTests.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Unit test not found"));
    }

    private void requireCatalogTest(String junitId) {
        boolean exists = testerClient.getCatalog().tests().stream()
                .map(TesterCatalogTest::testId)
                .anyMatch(junitId::equals);
        if (!exists) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Select a test published by the demo runner");
        }
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
}
