package io.github.emresurgun.backend.epic;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

/**
 * Provides project-scoped epic queries; used by EpicService, RequirementService and project model assembly.
 */
public interface EpicRepository extends JpaRepository<Epic, Long> {

    List<Epic> findAllByProject_IdOrderByCodeAsc(Long projectId);

    void deleteAllByProject_Id(Long projectId);
}
