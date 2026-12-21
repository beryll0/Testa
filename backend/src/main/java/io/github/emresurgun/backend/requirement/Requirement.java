package io.github.emresurgun.backend.requirement;

import io.github.emresurgun.backend.epic.Epic;
import io.github.emresurgun.backend.sprint.Sprint;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;

/**
 * Represents a functional requirement that belongs to an epic and is delivered in at most one sprint;
 * managed by RequirementService.
 */
@Entity
@Table(name = "requirements")
public class Requirement {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "epic_id", nullable = false)
    private Epic epic;

    // Null while the requirement is not yet planned into a sprint.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "sprint_id")
    private Sprint sprint;

    @NotBlank
    @Size(max = 20)
    @Column(nullable = false, length = 20)
    private String code;

    @NotBlank
    @Size(max = 200)
    @Column(nullable = false, length = 200)
    private String title;

    @Size(max = 4000)
    @Column(length = 4000)
    private String description;

    @NotBlank
    @Column(nullable = false, length = 20)
    private String priority;

    @Size(max = 4000)
    @Column(length = 4000)
    private String criteria;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Requirement() {
        // Required by JPA.
    }

    public Requirement(Epic epic, Sprint sprint, String code, String title, String description, String priority, String criteria) {
        this.epic = epic;
        this.sprint = sprint;
        this.code = code;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.criteria = criteria;
    }

    public void update(Sprint sprint, String title, String description, String priority, String criteria) {
        this.sprint = sprint;
        this.title = title;
        this.description = description;
        this.priority = priority;
        this.criteria = criteria;
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public Epic getEpic() { return epic; }
    public Sprint getSprint() { return sprint; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getPriority() { return priority; }
    public String getCriteria() { return criteria; }
    public Instant getCreatedAt() { return createdAt; }
}
