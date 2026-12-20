package io.github.emresurgun.backend.membership;

import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * Exposes project member listing and membership mutation endpoints; called by project UI clients.
 */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/members")
public class ProjectMembershipController {

    private final ProjectMembershipService membershipService;

    public ProjectMembershipController(ProjectMembershipService membershipService) {
        this.membershipService = membershipService;
    }

    @GetMapping
    public List<ProjectMemberResponse> getMembers(
            @PathVariable Long projectId,
            Authentication authentication
    ) {
        return membershipService.getMembers(projectId, authentication.getName());
    }

    @PostMapping
    public ResponseEntity<Map<String, Boolean>> addMember(
            @PathVariable Long projectId,
            @Valid @RequestBody AddProjectMemberRequest request,
            Authentication authentication
    ) {
        membershipService.addMember(projectId, request, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }

    @DeleteMapping("/{userId}")
    public ResponseEntity<Map<String, Boolean>> removeMember(
            @PathVariable Long projectId,
            @PathVariable Long userId,
            Authentication authentication
    ) {
        membershipService.removeMember(projectId, userId, authentication.getName());
        return ResponseEntity.ok(Map.of("ok", true));
    }
}
