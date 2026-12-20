package io.github.emresurgun.backend.testcase;

import io.github.emresurgun.backend.membership.ProjectAccessService;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import io.github.emresurgun.backend.requirement.Requirement;
import io.github.emresurgun.backend.requirement.RequirementRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;
import java.util.HashSet;
import java.util.List;

/** Creates requirement-bound scenarios and assigns each JUnit test to at most one scenario. */
@Service
public class TestScenarioService {
    private final TestScenarioRepository scenarios;
    private final UnitTestRepository unitTests;
    private final RequirementRepository requirements;
    private final ProjectRepository projects;
    private final ProjectAccessService access;

    public TestScenarioService(TestScenarioRepository scenarios, UnitTestRepository unitTests,
                               RequirementRepository requirements, ProjectRepository projects,
                               ProjectAccessService access) {
        this.scenarios = scenarios;
        this.unitTests = unitTests;
        this.requirements = requirements;
        this.projects = projects;
        this.access = access;
    }

    @Transactional(readOnly = true)
    public List<TestScenarioResponse> list(Long projectId, String email) {
        access.requireMemberOrAdmin(projectId, email);
        return scenarios.findAllByProject_IdOrderByIdAsc(projectId).stream().map(this::toResponse).toList();
    }

    @Transactional
    public TestScenarioResponse create(Long projectId, CreateTestScenarioRequest request, String email) {
        access.requireAuthorOrAdmin(projectId, email);
        Project project = getProject(projectId);
        Requirement requirement = getRequirementInProject(request.requirementId(), projectId);
        List<UnitTest> tests = validateTests(projectId, request.unitTestIds(), null);
        TestScenario scenario = scenarios.save(new TestScenario(project, requirement,
                request.title().trim(), clean(request.description())));
        tests.forEach(test -> test.assignTo(scenario));
        return TestScenarioResponse.from(scenario, tests);
    }

    @Transactional
    public TestScenarioResponse update(Long id, CreateTestScenarioRequest request, String email) {
        TestScenario scenario = getScenario(id);
        Long projectId = scenario.getProject().getId();
        access.requireAuthorOrAdmin(projectId, email);
        Requirement requirement = getRequirementInProject(request.requirementId(), projectId);
        List<UnitTest> nextTests = validateTests(projectId, request.unitTestIds(), id);
        List<UnitTest> oldTests = unitTests.findAllByScenario_IdOrderByIdAsc(id);
        oldTests.forEach(test -> test.assignTo(null));
        scenario.update(requirement, request.title().trim(), clean(request.description()));
        nextTests.forEach(test -> test.assignTo(scenario));
        return TestScenarioResponse.from(scenario, nextTests);
    }

    @Transactional
    public void delete(Long id, String email) {
        TestScenario scenario = getScenario(id);
        access.requireAuthorOrAdmin(scenario.getProject().getId(), email);
        unitTests.findAllByScenario_IdOrderByIdAsc(id).forEach(test -> test.assignTo(null));
        scenarios.delete(scenario);
    }

    private List<UnitTest> validateTests(Long projectId, List<Long> ids, Long currentScenarioId) {
        if (new HashSet<>(ids).size() != ids.size()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "A unit test can only be selected once");
        }
        List<UnitTest> tests = unitTests.findAllById(ids);
        if (tests.size() != ids.size() || tests.stream().anyMatch(test -> !test.getProject().getId().equals(projectId))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "All selected unit tests must belong to this project");
        }
        if (tests.stream().anyMatch(test -> test.getScenario() != null
                && !test.getScenario().getId().equals(currentScenarioId))) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A unit test can belong to only one scenario");
        }
        return tests;
    }

    private TestScenarioResponse toResponse(TestScenario scenario) {
        return TestScenarioResponse.from(scenario, unitTests.findAllByScenario_IdOrderByIdAsc(scenario.getId()));
    }

    private Requirement getRequirementInProject(Long requirementId, Long projectId) {
        Requirement requirement = requirements.findById(requirementId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Requirement not found"));
        if (!requirement.getEpic().getSprint().getProject().getId().equals(projectId)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Requirement belongs to another project");
        }
        return requirement;
    }

    private Project getProject(Long id) {
        return projects.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
    }

    private TestScenario getScenario(Long id) {
        return scenarios.findById(id).orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Test scenario not found"));
    }

    private static String clean(String value) { return value == null ? "" : value.trim(); }
}
