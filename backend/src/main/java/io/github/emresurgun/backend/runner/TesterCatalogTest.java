package io.github.emresurgun.backend.runner;

/** Describes one allow-listed test from the external demo runner catalog. */
public record TesterCatalogTest(String testId, String name, String description) { }
