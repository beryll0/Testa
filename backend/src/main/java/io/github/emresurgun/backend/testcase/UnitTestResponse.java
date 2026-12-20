package io.github.emresurgun.backend.testcase;

/** Frontend representation of a registered JUnit method and its optional scenario link. */
public record UnitTestResponse(Long id, String title, String description, String junitId,
                               Long scenarioId, String scenarioTitle, Long requirementId,
                               String requirementCode, String requirementTitle) {
    public static UnitTestResponse from(UnitTest test) {
        TestScenario scenario = test.getScenario();
        return new UnitTestResponse(test.getId(), test.getTitle(), test.getDescription(), test.getJunitId(),
                scenario == null ? null : scenario.getId(), scenario == null ? null : scenario.getTitle(),
                scenario == null ? null : scenario.getRequirement().getId(),
                scenario == null ? null : scenario.getRequirement().getCode(),
                scenario == null ? null : scenario.getRequirement().getTitle());
    }
}
