package io.github.emresurgun.backend.testcase;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

/** Queries test scenarios within a project. */
public interface TestScenarioRepository extends JpaRepository<TestScenario, Long> {
    List<TestScenario> findAllByProject_IdOrderByIdAsc(Long projectId);
    List<TestScenario> findAllByRequirement_IdOrderByIdAsc(Long requirementId);
    void deleteAllByProject_Id(Long projectId);
    void deleteAllByRequirement_Id(Long requirementId);
}
