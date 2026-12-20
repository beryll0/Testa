package io.github.emresurgun.backend.testrun;

import com.fasterxml.jackson.annotation.JsonProperty;

/** Selects exactly one unit test, test scenario, or requirement for execution. */
public record CreateTestRunRequest(@JsonProperty("unit_test_id") Long unitTestId,
                                   @JsonProperty("scenario_id") Long scenarioId,
                                   @JsonProperty("requirement_id") Long requirementId) { }
