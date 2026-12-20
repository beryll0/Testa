package io.github.emresurgun.backend.sprint;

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

/**
 * Exposes project-scoped sprint list/create and sprint update/delete endpoints to frontend clients.
 */
@RestController
@RequestMapping("/api/v1")
public class SprintController {

    private final SprintService sprintService;

    public SprintController(SprintService sprintService) {
        this.sprintService = sprintService;
    }

    @GetMapping("/projects/{projectId}/sprints")
    public List<SprintResponse> getProjectSprints(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return sprintService.getProjectSprints(projectId, authentication.getName());
    }

    @PostMapping("/projects/{projectId}/sprints")
    public ResponseEntity<SprintResponse> createSprint(
            @PathVariable Long projectId,
            @Valid @RequestBody SprintRequest request,
            Authentication authentication
    ) {
        SprintResponse response = sprintService.createSprint(projectId, request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/sprints/{sprintId}")
    public ResponseEntity<Map<String, Boolean>> updateSprint(
            @PathVariable Long sprintId,
            @Valid @RequestBody SprintRequest request,
            Authentication authentication
    ) {
        sprintService.updateSprint(sprintId, request, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @DeleteMapping("/sprints/{sprintId}")
    public ResponseEntity<Map<String, Boolean>> deleteSprint(
            @PathVariable Long sprintId,
            Authentication authentication
    ) {
        sprintService.deleteSprint(sprintId, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
