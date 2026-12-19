package io.github.emresurgun.backend.epic;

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
 * Exposes project-scoped epic listing/creation and epic update/deletion endpoints to frontend clients.
 */
@RestController
@RequestMapping("/api/v1")
public class EpicController {

    private final EpicService epicService;

    public EpicController(EpicService epicService) {
        this.epicService = epicService;
    }

    @GetMapping("/projects/{projectId}/epics")
    public List<EpicResponse> getProjectEpics(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return epicService.getProjectEpics(projectId, authentication.getName());
    }

    @PostMapping("/projects/{projectId}/epics")
    public ResponseEntity<EpicResponse> createEpic(
            @PathVariable Long projectId,
            @Valid @RequestBody EpicRequest request,
            Authentication authentication
    ) {
        EpicResponse response = epicService.createEpic(projectId, request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @PutMapping("/epics/{epicId}")
    public ResponseEntity<Map<String, Boolean>> updateEpic(
            @PathVariable Long epicId,
            @Valid @RequestBody EpicRequest request,
            Authentication authentication
    ) {
        epicService.updateEpic(epicId, request, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @DeleteMapping("/epics/{epicId}")
    public ResponseEntity<Map<String, Boolean>> deleteEpic(
            @PathVariable Long epicId,
            Authentication authentication
    ) {
        epicService.deleteEpic(epicId, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
