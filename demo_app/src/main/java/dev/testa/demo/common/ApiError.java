package dev.testa.demo.common;

import java.time.Instant;
import java.util.List;

/** Common body of every error response. */
public record ApiError(
        Instant timestamp,
        int status,
        String code,
        String message,
        String path,
        List<String> details) {
}
