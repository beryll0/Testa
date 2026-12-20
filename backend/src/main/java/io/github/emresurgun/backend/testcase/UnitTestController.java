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

/** Exposes project-scoped unit-test catalog endpoints used by the frontend. */
@RestController
@RequestMapping("/api/v1")
public class UnitTestController {
    private final UnitTestService service;
    public UnitTestController(UnitTestService service) { this.service = service; }

    @GetMapping("/projects/{projectId}/unit-tests")
    public List<UnitTestResponse> list(@PathVariable Long projectId, Authentication auth) {
        return service.list(projectId, auth.getName());
    }

    @PostMapping("/projects/{projectId}/unit-tests")
    public ResponseEntity<UnitTestResponse> create(@PathVariable Long projectId, @Valid @RequestBody CreateUnitTestRequest request, Authentication auth) {
        return ResponseEntity.status(HttpStatus.CREATED).body(service.create(projectId, request, auth.getName()));
    }

    @GetMapping("/unit-tests/{id}")
    public UnitTestResponse get(@PathVariable Long id, Authentication auth) { return service.get(id, auth.getName()); }

    @PutMapping("/unit-tests/{id}")
    public UnitTestResponse update(@PathVariable Long id, @Valid @RequestBody CreateUnitTestRequest request, Authentication auth) {
        return service.update(id, request, auth.getName());
    }

    @DeleteMapping("/unit-tests/{id}")
    public ResponseEntity<Map<String, Boolean>> delete(@PathVariable Long id, Authentication auth) {
        service.delete(id, auth.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
