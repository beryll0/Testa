package io.github.emresurgun.backend.sprint;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Provides project-scoped sprint persistence and lookup operations; used by SprintService and EpicService.
 */
public interface SprintRepository extends JpaRepository<Sprint, Long> {

    List<Sprint> findAllByProject_IdOrderByStartDateAsc(Long projectId);

    void deleteAllByProject_Id(Long projectId);
}
