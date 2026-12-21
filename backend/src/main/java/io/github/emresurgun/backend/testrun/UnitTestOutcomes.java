package io.github.emresurgun.backend.testrun;

import org.springframework.stereotype.Component;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Works out the current result of each unit test: the outcome of its most recent finished run.
 * A test that has never produced a result (or is only queued or running) counts as waiting.
 */
@Component
public class UnitTestOutcomes {
    public static final String PASSED = "passed";
    public static final String FAILED = "failed";
    public static final String WAITING = "waiting";

    private final TestRunItemRepository items;

    public UnitTestOutcomes(TestRunItemRepository items) {
        this.items = items;
    }

    /** Unit test id to passed or failed; tests without a finished result are absent (waiting). */
    public Map<Long, String> forProject(Long projectId) {
        Map<Long, String> outcomes = new HashMap<>();
        // Ordered oldest to newest, so a later result overwrites an earlier one.
        for (TestRunItem item : items.findAllByUnitTest_Project_IdAndStatusInOrderByIdAsc(
                projectId, List.of("PASSED", "FAILED", "ERROR", "BUILD_FAILED"))) {
            outcomes.put(item.getUnitTest().getId(), "PASSED".equals(item.getStatus()) ? PASSED : FAILED);
        }
        return outcomes;
    }
}
