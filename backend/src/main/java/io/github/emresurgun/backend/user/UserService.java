package io.github.emresurgun.backend.user;

import io.github.emresurgun.backend.membership.ProjectMembership;
import io.github.emresurgun.backend.membership.ProjectMembershipRepository;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Locale;

/**
 * Implements user listing, account creation, password hashing, and protected account deactivation;
 * called by UserController.
 */

@Service
public class UserService {

    private static final String PROJECT_MANAGER = "Project Manager";

    private final UserRepository userRepository;
    private final ProjectMembershipRepository membershipRepository;
    private final PasswordEncoder passwordEncoder;

    public UserService(
            UserRepository userRepository,
            ProjectMembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder
    ) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsers() {
        return userRepository.findAllByEnabledTrue(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional
    public UserResponse createUser(CreateUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A user with this email already exists");
        }

        // New accounts can be admins, but only an admin caller can reach this operation.
        User user = new User(
                request.name().trim(),
                normalizedEmail,
                passwordEncoder.encode(request.password()),
                request.admin(),
                false
        );

        return toResponse(userRepository.save(user));
    }

    @Transactional
    public void deleteUser(Long userId, String actingEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));

        if (user.isSystemAccount()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "The system account cannot be deleted");
        }
        if (user.getEmail().equalsIgnoreCase(actingEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "You cannot delete your own account");
        }

        if (user.isEnabled()) {
            for (ProjectMembership membership : membershipRepository.findAllByUser_IdAndRole(userId, PROJECT_MANAGER)) {
                if (membershipRepository.countByProject_IdAndRoleAndUser_EnabledTrue(
                        membership.getProject().getId(), PROJECT_MANAGER
                ) <= 1) {
                    throw new ResponseStatusException(
                            HttpStatus.CONFLICT,
                            "Cannot deactivate the only Project Manager of a project"
                    );
                }
            }
        }

        // Keep historical references intact while removing the account from active use.
        user.deactivate();
        userRepository.save(user);
    }

    private UserResponse toResponse(User user) {
        return new UserResponse(
                user.getId(),
                user.getName(),
                user.getEmail(),
                user.isAdmin(),
                user.isSystemAccount()
        );
    }
}
