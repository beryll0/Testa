package io.github.emresurgun.backend.epic;

import io.github.emresurgun.backend.project.Project;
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
import java.time.LocalDate;

/**
 * Represents an epic: a dated block of work inside a project that groups requirements; the sprints that
 * deliver those requirements must fall inside its date range. Persisted and managed by EpicService.
 */
@Entity
@Table(name = "epics")
public class Epic {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    // The database columns stay nullable so existing rows can be migrated; EpicService requires all of them.
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "project_id")
    private Project project;

    @NotBlank
    @Size(max = 20)
    @Column(nullable = false, length = 20)
    private String code;

    @NotBlank
    @Size(max = 160)
    @Column(nullable = false, length = 160)
    private String title;

    @Size(max = 2000)
    @Column(length = 2000)
    private String description;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Epic() {
        // Required by JPA.
    }

    public Epic(Project project, String code, String title, String description, LocalDate startDate, LocalDate endDate) {
        this.project = project;
        this.code = code;
        this.title = title;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    public void update(String title, String description, LocalDate startDate, LocalDate endDate) {
        this.title = title;
        this.description = description;
        this.startDate = startDate;
        this.endDate = endDate;
    }

    /** True when the sprint's dates lie completely inside this epic's date range. */
    public boolean covers(Sprint sprint) {
        return covers(sprint.getStartDate(), sprint.getEndDate());
    }

    public boolean covers(LocalDate from, LocalDate to) {
        // An epic without dates (not yet migrated) does not restrict its sprints.
        if (startDate == null || endDate == null) {
            return true;
        }
        return !from.isBefore(startDate) && !to.isAfter(endDate);
    }

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public String getCode() { return code; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public LocalDate getStartDate() { return startDate; }
    public LocalDate getEndDate() { return endDate; }
    public Instant getCreatedAt() { return createdAt; }
}
