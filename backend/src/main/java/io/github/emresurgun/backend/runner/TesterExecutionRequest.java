package io.github.emresurgun.backend.runner;

import java.util.List;

/** Requests execution of registered catalog IDs without sending source code to the runner. */
public record TesterExecutionRequest(String requestId, List<String> testIds) { }
