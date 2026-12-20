package io.github.emresurgun.backend.requirement;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Provides project and epic scoped requirement queries; used by RequirementService and project model assembly.
 */
public interface RequirementRepository extends JpaRepository<Requirement, Long> {

    List<Requirement> findAllByEpic_Sprint_Project_IdOrderByCodeAsc(Long projectId);
    List<Requirement> findAllByEpic_IdOrderByCodeAsc(Long epicId);

    boolean existsByCodeAndEpic_Sprint_Project_Id(String code, Long projectId);

    void deleteAllByEpic_Id(Long epicId);

    void deleteAllByEpic_Sprint_Project_Id(Long projectId);
}
