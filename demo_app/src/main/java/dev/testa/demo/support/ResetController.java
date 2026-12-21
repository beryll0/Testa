package dev.testa.demo.support;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * Resets data when tests are run from outside against a running demo server.
 * Disabled by default: enable with demo.reset-endpoint.enabled=true.
 */
@RestController
@ConditionalOnProperty(name = "demo.reset-endpoint.enabled", havingValue = "true")
class ResetController {

    private final DemoDataReset reset;

    ResetController(DemoDataReset reset) {
        this.reset = reset;
    }

    @PostMapping("/api/v1/test-support/reset")
    ResponseEntity<Void> reset() {
        reset.reset();
        return ResponseEntity.noContent().build();
    }
}
