package io.github.emresurgun.backend.testrun;

import io.github.emresurgun.backend.membership.ProjectAccessService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/** Provides authenticated project APIs to start and inspect asynchronous JUnit runs. */
@RestController
@RequestMapping("/api/v1")
public class TestRunController {
    private final TestRunService service;
    private final ProjectAccessService access;

    public TestRunController(TestRunService service, ProjectAccessService access) {
        this.service = service;
        this.access = access;
    }

    @PostMapping("/projects/{projectId}/test-runs")
    public TestRunResponse create(@PathVariable Long projectId, @RequestBody CreateTestRunRequest request,
                                  Authentication authentication) {
        return service.create(projectId, request, authentication.getName());
    }

    @GetMapping("/projects/{projectId}/test-runs")
    public List<TestRunResponse> list(@PathVariable Long projectId, Authentication authentication) {
        access.requireMemberOrAdmin(projectId, authentication.getName());
        return service.list(projectId, authentication.getName());
    }

    @GetMapping("/test-runs/{id}")
    public TestRunResponse get(@PathVariable Long id, Authentication authentication) {
        return service.get(id, authentication.getName());
    }
}
