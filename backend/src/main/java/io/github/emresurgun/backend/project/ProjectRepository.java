package io.github.emresurgun.backend.project;

import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Provides database persistence and lookup operations for projects; used by project and membership services.
 */
public interface ProjectRepository extends JpaRepository<Project, Long> {
}
