package io.github.emresurgun.backend.testrun;

/** Returns one unit-test result and its captured JUnit diagnostics to Testa clients. */
public record TestRunItemResponse(Long unitTestId, String testTitle, String junitId,
                                  String status, Long durationMillis, String message,
                                  String stackTrace) {
    static TestRunItemResponse from(TestRunItem item) {
        return new TestRunItemResponse(item.getUnitTest().getId(), item.getUnitTest().getTitle(),
                item.getUnitTest().getJunitId(), item.getStatus(), item.getDurationMillis(),
                item.getMessage(), item.getStackTrace());
    }
}
