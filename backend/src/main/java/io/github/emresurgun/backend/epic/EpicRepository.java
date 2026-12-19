package io.github.emresurgun.backend.epic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Provides sprint/project-scoped epic queries; used by EpicService and SprintService deletion guards.
 */
public interface EpicRepository extends JpaRepository<Epic, Long> {

    List<Epic> findAllBySprint_IdOrderByCodeAsc(Long sprintId);

    List<Epic> findAllBySprint_Project_IdOrderByCodeAsc(Long projectId);

    boolean existsBySprint_Id(Long sprintId);

    boolean existsByCodeAndSprint_Project_Id(String code, Long projectId);

    void deleteAllBySprint_Project_Id(Long projectId);
}
