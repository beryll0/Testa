package io.github.emresurgun.backend.requirement;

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
 * Exposes project requirement listing/creation and requirement update/deletion endpoints to frontend clients.
 */
@RestController
@RequestMapping("/api/v1")
public class RequirementController {

    private final RequirementService requirementService;

    public RequirementController(RequirementService requirementService) {
        this.requirementService = requirementService;
    }

    @GetMapping("/projects/{projectId}/requirements")
    public List<RequirementResponse> getProjectRequirements(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return requirementService.getProjectRequirements(projectId, authentication.getName());
    }

    @PostMapping("/projects/{projectId}/requirements")
    public ResponseEntity<Map<String, Long>> createRequirement(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateRequirementRequest request,
            Authentication authentication
    ) {
        RequirementResponse response = requirementService.createRequirement(projectId, request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", response.id()));
    }

    @PutMapping("/requirements/{requirementId}")
    public ResponseEntity<Map<String, Boolean>> updateRequirement(
            @PathVariable Long requirementId,
            @Valid @RequestBody UpdateRequirementRequest request,
            Authentication authentication
    ) {
        requirementService.updateRequirement(requirementId, request, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @DeleteMapping("/requirements/{requirementId}")
    public ResponseEntity<Map<String, Boolean>> deleteRequirement(
            @PathVariable Long requirementId,
            Authentication authentication
    ) {
        requirementService.deleteRequirement(requirementId, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
