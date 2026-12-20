package io.github.emresurgun.backend.testrun;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/** Reads execution records in project history order. */
public interface TestRunRepository extends JpaRepository<TestRun, Long> {
    List<TestRun> findAllByProject_IdOrderByCreatedAtDesc(Long projectId);
    boolean existsByProject_Id(Long projectId);
}
