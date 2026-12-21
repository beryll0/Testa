package io.github.emresurgun.backend.testcase;

import java.util.List;
import java.util.Map;

/** Frontend representation of a requirement-bound group of independent unit tests. */
public record TestScenarioResponse(Long id, String title, String description, Long requirementId,
                                   String requirementCode, String requirementTitle, List<UnitTestResponse> unitTests) {
    public static TestScenarioResponse from(TestScenario scenario, List<UnitTest> tests) {
        return from(scenario, tests, Map.of());
    }

    public static TestScenarioResponse from(TestScenario scenario, List<UnitTest> tests, Map<Long, String> outcomes) {
        return new TestScenarioResponse(scenario.getId(), scenario.getTitle(), scenario.getDescription(),
                scenario.getRequirement().getId(), scenario.getRequirement().getCode(),
                scenario.getRequirement().getTitle(), tests.stream().map(test -> UnitTestResponse.from(test, outcomes)).toList());
    }
}
