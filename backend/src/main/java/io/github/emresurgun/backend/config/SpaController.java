package io.github.emresurgun.backend.config;

import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

/**
 * Returns the React application shell for browser routes; used by Spring MVC so direct links and
 * browser refreshes work when the frontend is served from the backend image.
 */
@Controller
public class SpaController {

    @GetMapping({
            "/",
            "/tree",
            "/requirements",
            "/sprints",
            "/epics",
            "/test-cases",
            "/test-scenarios",
            "/runs",
            "/project",
            "/users",
            "/unit-tests/{id}",
            "/s/{id}",
            "/e/{id}",
            "/r/{id}",
            "/t/{id}",
            "/run/{id}"
    })
    public String forwardToFrontend() {
        return "forward:/index.html";
    }
}
