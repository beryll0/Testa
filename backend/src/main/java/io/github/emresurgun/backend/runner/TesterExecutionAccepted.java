package io.github.emresurgun.backend.runner;

/** Identifies an asynchronous execution accepted by the external demo runner. */
public record TesterExecutionAccepted(String executionId, String status) { }
