package io.github.emresurgun.backend.requirement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Provides project, epic and sprint scoped requirement queries; used by requirement, epic and sprint services
 * and project model assembly.
 */
public interface RequirementRepository extends JpaRepository<Requirement, Long> {

    List<Requirement> findAllByEpic_Project_IdOrderByCodeAsc(Long projectId);

    List<Requirement> findAllByEpic_IdOrderByCodeAsc(Long epicId);

    List<Requirement> findAllBySprint_IdOrderByCodeAsc(Long sprintId);

    boolean existsBySprint_Id(Long sprintId);

    void deleteAllByEpic_Id(Long epicId);

    void deleteAllByEpic_Project_Id(Long projectId);
}
