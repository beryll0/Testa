package io.github.emresurgun.backend.user;

import io.github.emresurgun.backend.membership.ProjectMembership;
import io.github.emresurgun.backend.membership.ProjectMembershipRepository;
import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.project.ProjectRepository;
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
    private final ProjectRepository projectRepository;

    public UserService(
            UserRepository userRepository,
            ProjectMembershipRepository membershipRepository,
            PasswordEncoder passwordEncoder,
            ProjectRepository projectRepository
    ) {
        this.userRepository = userRepository;
        this.membershipRepository = membershipRepository;
        this.passwordEncoder = passwordEncoder;
        this.projectRepository = projectRepository;
    }

    @Transactional(readOnly = true)
    public List<UserResponse> getUsers() {
        return userRepository.findAllByEnabledTrue(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<AdminUserResponse> getAllUsersForAdmin() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream()
                .map(user -> new AdminUserResponse(
                        user.getId(), user.getName(), user.getEmail(), user.isEnabled(), user.isSystemAccount(),
                        membershipRepository.findAllByUser_IdOrderByIdAsc(user.getId()).stream()
                                .map(membership -> new AdminUserResponse.ProjectRole(
                                        membership.getProject().getId(), membership.getProject().getName(), membership.getRole()
                                ))
                                .toList()
                ))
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
    public AdminUserResponse createProjectUser(CreateProjectUserRequest request) {
        String normalizedEmail = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmail(normalizedEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "A user with this email already exists");
        }
        Project project = projectRepository.findById(request.projectId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Project not found"));
        User user = userRepository.save(new User(
                request.name().trim(), normalizedEmail, passwordEncoder.encode(request.password()), false, false
        ));
        membershipRepository.save(new ProjectMembership(project, user, request.projectRole()));
        return new AdminUserResponse(
                user.getId(), user.getName(), user.getEmail(), user.isEnabled(), user.isSystemAccount(),
                List.of(new AdminUserResponse.ProjectRole(project.getId(), project.getName(), request.projectRole()))
        );
    }

    @Transactional
    public void changePassword(String email, String currentPassword, String newPassword) {
        String normalizedEmail = email.trim().toLowerCase(Locale.ROOT);
        User user = userRepository.findByEmail(normalizedEmail)
                .filter(User::isEnabled)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Active user not found"));

        if (!passwordEncoder.matches(currentPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Current password is incorrect");
        }
        if (passwordEncoder.matches(newPassword, user.getPasswordHash())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "New password must differ from current password");
        }

        user.changePassword(passwordEncoder.encode(newPassword));
    }

    @Transactional
    public void deleteUser(Long userId, String actingEmail) {
        deactivateUser(userId, actingEmail);
    }

    @Transactional
    public void deactivateUser(Long userId, String actingEmail) {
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

    @Transactional
    public void activateUser(Long userId, String actingEmail) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
        if (user.getEmail().equalsIgnoreCase(actingEmail)) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Your own account is already active");
        }
        user.activate();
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
