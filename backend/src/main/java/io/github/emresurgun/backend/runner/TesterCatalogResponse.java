package io.github.emresurgun.backend.runner;

import java.util.List;

/** Reports the compiled demo revision and the tests the external runner can execute. */
public record TesterCatalogResponse(String revision, String buildStatus, String buildError,
                                    List<TesterCatalogTest> tests) { }
