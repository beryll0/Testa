package io.github.emresurgun.backend.runner;

/** Contains the automatic JUnit outcome and diagnostics for one catalog test. */
public record TesterTestResult(String testId, String status, Long durationMillis,
                               String message, String stackTrace) { }
