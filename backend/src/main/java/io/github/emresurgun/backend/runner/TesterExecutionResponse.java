package io.github.emresurgun.backend.runner;

import java.time.Instant;
import java.util.List;

/** Reports build and JUnit execution outcomes from the external runner. */
public record TesterExecutionResponse(String executionId, String status, String buildStatus,
                                      String buildError, Instant startedAt, Instant finishedAt,
                                      Long durationMillis, List<TesterTestResult> tests) { }
