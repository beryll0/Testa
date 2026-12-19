package io.github.emresurgun.backend.testcase;

import java.util.List;

/** Frontend representation of a requirement-bound group of independent unit tests. */
public record TestScenarioResponse(Long id, String title, String description, Long requirementId,
                                   String requirementCode, String requirementTitle, List<UnitTestResponse> unitTests) {
    public static TestScenarioResponse from(TestScenario scenario, List<UnitTest> tests) {
        return new TestScenarioResponse(scenario.getId(), scenario.getTitle(), scenario.getDescription(),
                scenario.getRequirement().getId(), scenario.getRequirement().getCode(),
                scenario.getRequirement().getTitle(), tests.stream().map(UnitTestResponse::from).toList());
    }
}
