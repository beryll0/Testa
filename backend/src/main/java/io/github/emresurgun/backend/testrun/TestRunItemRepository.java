package io.github.emresurgun.backend.testrun;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

/** Reads the per-unit-test outcomes belonging to one execution. */
public interface TestRunItemRepository extends JpaRepository<TestRunItem, Long> {
    List<TestRunItem> findAllByTestRun_IdOrderByIdAsc(Long testRunId);
    Optional<TestRunItem> findByTestRun_IdAndUnitTest_JunitId(Long testRunId, String junitId);
    boolean existsByUnitTest_Id(Long unitTestId);
}
