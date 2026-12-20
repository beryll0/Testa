package io.github.emresurgun.backend.user;

import io.github.emresurgun.backend.membership.ProjectMembership;
import io.github.emresurgun.backend.membership.ProjectMembershipRepository;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

/**
 * Ensures the permanent admin system account and an initial project managed by that account exist;
 * invoked by Spring Boot during application startup.
 */

@Component
public class SystemAccountInitializer implements ApplicationRunner {

    private final UserRepository userRepository;
    private final ProjectRepository projectRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;
    private final String name;
    private final String email;
    private final String password;

    public SystemAccountInitializer(
            UserRepository userRepository,
            ProjectRepository projectRepository,
            ProjectMembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder,
            @Value("${app.system-account.name:Testa System Account}") String name,
            @Value("${app.system-account.email:}") String email,
            @Value("${app.system-account.password:}") String password
    ) {
        this.userRepository = userRepository;
        this.projectRepository = projectRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
        this.name = name;
        this.email = email;
        this.password = password;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        User systemAccount = userRepository.findBySystemAccountTrue().orElse(null);
        if (systemAccount != null) {
            if (!systemAccount.isAdmin() || !systemAccount.isEnabled()) {
                throw new IllegalStateException("The system account must be enabled and have admin privileges");
            }
        } else {
            if (email.isBlank() || password.isBlank()) {
                throw new IllegalStateException(
                        "Set SYSTEM_ACCOUNT_EMAIL and SYSTEM_ACCOUNT_PASSWORD to create the system account"
                );
            }

            if (userRepository.existsByEmail(email.trim().toLowerCase(java.util.Locale.ROOT))) {
                throw new IllegalStateException(
                        "SYSTEM_ACCOUNT_EMAIL is already used by a non-system account"
                );
            }

            // Bootstrap the permanent admin account with a password hash, never a raw password.
            systemAccount = userRepository.save(new User(name, email, passwordEncoder.encode(password), true, true));
        }

        ensureInitialProject(systemAccount);
    }

    private void ensureInitialProject(User systemAccount) {
        if (projectRepository.count() != 0) {
            return;
        }

        Project project = projectRepository.save(new Project(
                "Local Integration Demo",
                "Default project created for local development and demonstration.",
                "active"
        ));
        membershipRepository.save(new ProjectMembership(project, systemAccount, "Project Manager"));
    }
}
