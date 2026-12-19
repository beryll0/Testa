package io.github.emresurgun.backend.user;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.Locale;

@Entity
@Table(
        name = "users",
        uniqueConstraints = @UniqueConstraint(name = "uk_users_email", columnNames = "email")
)
/**
 * Defines the persisted user account, including its admin and protected system-account flags; used by
 * JPA, authentication, and user-management services.
 */
public class User {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 120)
    @Column(nullable = false, length = 120)
    private String name;

    @NotBlank
    @Email
    @Size(max = 254)
    @Column(nullable = false, length = 254)
    private String email;

    // Store only a PasswordEncoder hash; never store the raw password.
    @NotBlank
    @Column(name = "password_hash", nullable = false)
    private String passwordHash;

    @Column(nullable = false)
    private boolean enabled = true;

    // Admin grants elevated permissions; the system account is separately protected from deletion.
    @Column(nullable = false)
    private boolean admin;

    @Column(name = "system_account", nullable = false)
    private boolean systemAccount;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected User() {
        // Required by JPA.
    }

    public User(String name, String email, String passwordHash) {
        this(name, email, passwordHash, false, false);
    }

    public User(String name, String email, String passwordHash, boolean admin, boolean systemAccount) {
        this.name = name;
        this.email = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        this.passwordHash = passwordHash;
        this.admin = admin;
        this.systemAccount = systemAccount;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getEmail() {
        return email;
    }

    public String getPasswordHash() {
        return passwordHash;
    }

    public boolean isEnabled() {
        return enabled;
    }

    public void deactivate() {
        if (systemAccount) {
            throw new IllegalStateException("The system account cannot be deactivated");
        }
        enabled = false;
    }

    public void activate() {
        enabled = true;
    }

    public void changePassword(String passwordHash) {
        this.passwordHash = passwordHash;
    }

    public boolean isAdmin() {
        return admin;
    }

    public boolean isSystemAccount() {
        return systemAccount;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }
}
