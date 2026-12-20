package io.github.emresurgun.backend.user;

import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Provides database queries for user accounts; used by authentication, account management, and system-
 * account initialization.
 */

public interface UserRepository extends JpaRepository<User, Long> {

    // Authentication uses this lookup after normalizing the submitted email.
    Optional<User> findByEmail(String email);

    // Account creation can check for a duplicate email before attempting to save.
    boolean existsByEmail(String email);

    // Startup uses this lookup to ensure that the protected system account exists.
    Optional<User> findBySystemAccountTrue();

    // The project member picker should not offer deactivated accounts.
    List<User> findAllByEnabledTrue(Sort sort);
}
