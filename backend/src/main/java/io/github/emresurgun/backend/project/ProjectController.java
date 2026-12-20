package io.github.emresurgun.backend.project;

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
 * Exposes project CRUD, project listing, and project model endpoints; called by frontend clients.
 */
@RestController
@RequestMapping("/api/v1")
public class ProjectController {

    private final ProjectService projectService;
    private final ProjectModelService projectModelService;

    public ProjectController(ProjectService projectService, ProjectModelService projectModelService) {
        this.projectService = projectService;
        this.projectModelService = projectModelService;
    }

    @PostMapping("/projects")
    public ResponseEntity<ProjectCreatedResponse> createProject(
            @Valid @RequestBody CreateProjectRequest request,
            Authentication authentication
    ) {
        ProjectCreatedResponse response = projectService.createProject(request, authentication.getName());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/me/projects")
    public List<ProjectSummaryResponse> getMyProjects(Authentication authentication) {
        return projectService.getMyProjects(authentication.getName());
    }

    @GetMapping("/projects/{projectId}/model")
    public ProjectModelResponse getProjectModel(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return projectModelService.getProjectModel(projectId, authentication.getName());
    }

    @PutMapping("/projects/{projectId}")
    public ResponseEntity<Map<String, Boolean>> updateProject(
            @PathVariable Long projectId,
            @Valid @RequestBody CreateProjectRequest request,
            Authentication authentication
    ) {
        projectService.updateProject(projectId, request, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @DeleteMapping("/projects/{projectId}")
    public ResponseEntity<Map<String, Boolean>> deleteProject(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        projectService.deleteProject(projectId, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
