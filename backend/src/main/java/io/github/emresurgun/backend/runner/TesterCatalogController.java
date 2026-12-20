package io.github.emresurgun.backend.runner;

import io.github.emresurgun.backend.membership.ProjectAccessService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Exposes the allow-listed tests from the external demo runner to project members. */
@RestController
@RequestMapping("/api/v1/projects/{projectId}/tester")
public class TesterCatalogController {
    private final TesterClient testerClient;
    private final ProjectAccessService access;

    public TesterCatalogController(TesterClient testerClient, ProjectAccessService access) {
        this.testerClient = testerClient;
        this.access = access;
    }

    @GetMapping("/catalog")
    public TesterCatalogResponse catalog(@PathVariable Long projectId, Authentication authentication) {
        access.requireMemberOrAdmin(projectId, authentication.getName());
        return testerClient.getCatalog();
    }
}
