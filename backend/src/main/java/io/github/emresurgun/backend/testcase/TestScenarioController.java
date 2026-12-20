package io.github.emresurgun.backend.testcase;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import java.util.List;
import java.util.Map;

/** Exposes requirement-bound scenario endpoints used by the frontend. */
@RestController
@RequestMapping("/api/v1")
public class TestScenarioController {
    private final TestScenarioService service;
    public TestScenarioController(TestScenarioService service) { this.service = service; }

    @GetMapping("/projects/{projectId}/test-scenarios")
    public List<TestScenarioResponse> list(@PathVariable Long projectId, Authentication auth) {
        return service.list(projectId, auth.getName());
    }

    @PostMapping("/projects/{projectId}/test-scenarios")
    public ResponseEntity<TestScenarioResponse> create(@PathVariable Long projectId, @Valid @RequestBody CreateTestScenarioRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(projectId, request, auth.getName()));
    }

    @PutMapping("/test-scenarios/{id}")
    public TestScenarioResponse update(@PathVariable Long id, @Valid @RequestBody CreateTestScenarioRequest request, Authentication auth) {
        return service.update(id, request, auth.getName());
    }

    @DeleteMapping("/test-scenarios/{id}")
    public ResponseEntity<Map<String, Boolean>> delete(@PathVariable Long id, Authentication auth) {
        service.delete(id, auth.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
