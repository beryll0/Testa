package io.github.emresurgun.backend.testcase;

import java.util.Map;

/** Frontend representation of a registered JUnit method and its optional scenario link. */
public record UnitTestResponse(Long id, String title, String description, String junitId,
                               Long scenarioId, String scenarioTitle, Long requirementId,
                               String requirementCode, String requirementTitle, String status) {
    /** Without run history: the test is waiting for its first result. */
    public static UnitTestResponse from(UnitTest test) {
        return from(test, "waiting");
    }

    public static UnitTestResponse from(UnitTest test, Map<Long, String> outcomes) {
        return from(test, outcomes.getOrDefault(test.getId(), "waiting"));
    }

    private static UnitTestResponse from(UnitTest test, String status) {
        TestScenario scenario = test.getScenario();
        return new UnitTestResponse(test.getId(), test.getTitle(), test.getDescription(), test.getJunitId(),
                scenario == null ? null : scenario.getId(), scenario == null ? null : scenario.getTitle(),
                scenario == null ? null : scenario.getRequirement().getId(),
                scenario == null ? null : scenario.getRequirement().getCode(),
                scenario == null ? null : scenario.getRequirement().getTitle(), status);
    }
}
