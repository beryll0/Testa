package io.github.emresurgun.backend.testcase;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.util.List;

/** Queries registered JUnit methods within a project. */
public interface UnitTestRepository extends JpaRepository<UnitTest, Long> {
    List<UnitTest> findAllByProject_IdOrderByIdAsc(Long projectId);
    List<UnitTest> findAllByScenario_IdOrderByIdAsc(Long scenarioId);
    boolean existsByProject_IdAndJunitId(Long projectId, String junitId);
    boolean existsByProject_IdAndJunitIdAndIdNot(Long projectId, String junitId, Long id);
    @Modifying
    @Query("update UnitTest u set u.scenario = null where u.scenario.id in (select s.id from TestScenario s where s.project.id = :projectId)")
    void detachAllFromProjectScenarios(@Param("projectId") Long projectId);
    @Modifying
    @Query("update UnitTest u set u.scenario = null where u.scenario.requirement.id = :requirementId")
    void detachAllFromRequirement(@Param("requirementId") Long requirementId);
    void deleteAllByProject_Id(Long projectId);
}
