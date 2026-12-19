package io.github.emresurgun.backend.user;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {

    // Authentication uses this lookup after normalizing the submitted email.
    Optional<User> findByEmail(String email);

    // Account creation can check for a duplicate email before attempting to save.
    boolean existsByEmail(String email);
}
