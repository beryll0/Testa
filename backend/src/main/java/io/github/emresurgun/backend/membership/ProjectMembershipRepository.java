package io.github.emresurgun.backend.membership;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Provides queries for project memberships; used by project listing and membership management services.
 */
public interface ProjectMembershipRepository extends JpaRepository<ProjectMembership, Long> {

    List<ProjectMembership> findAllByUser_IdAndUser_EnabledTrue(Long userId);

    List<ProjectMembership> findAllByUser_IdOrderByIdAsc(Long userId);

    List<ProjectMembership> findAllByProject_IdAndUser_EnabledTrueOrderByIdAsc(Long projectId);

    Optional<ProjectMembership> findByProject_IdAndUser_Id(Long projectId, Long userId);

    boolean existsByProject_IdAndUser_Id(Long projectId, Long userId);

    long countByProject_IdAndRoleAndUser_EnabledTrue(Long projectId, String role);

    List<ProjectMembership> findAllByUser_IdAndRole(Long userId, String role);

    void deleteAllByProject_Id(Long projectId);
}
