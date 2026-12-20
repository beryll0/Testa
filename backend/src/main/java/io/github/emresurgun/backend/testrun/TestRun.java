package io.github.emresurgun.backend.testrun;

import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.requirement.Requirement;
import io.github.emresurgun.backend.testcase.TestScenario;
import io.github.emresurgun.backend.user.User;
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
import java.time.Instant;

/** Persists one Testa request to execute a unit test, scenario, or requirement through the external runner. */
@Entity
@Table(name = "test_runs")
public class TestRun {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scenario_id")
    private TestScenario scenario;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "requirement_id")
    private Requirement requirement;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requested_by_id", nullable = false)
    private User requestedBy;

    @Column(name = "runner_execution_id", length = 120)
    private String runnerExecutionId;

    @Column(name = "runner_revision", length = 120)
    private String runnerRevision;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "build_error", length = 4000)
    private String buildError;

    @Column(name = "started_at")
    private Instant startedAt;

    @Column(name = "finished_at")
    private Instant finishedAt;

    @Column(name = "duration_millis")
    private Long durationMillis;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected TestRun() { }

    public TestRun(Project project, TestScenario scenario, Requirement requirement, User requestedBy) {
        this.project = project;
        this.scenario = scenario;
        this.requirement = requirement;
        this.requestedBy = requestedBy;
        this.status = "QUEUED";
    }

    public void accepted(String runnerExecutionId, String status, String runnerRevision) {
        this.runnerExecutionId = runnerExecutionId;
        this.status = status;
        this.runnerRevision = runnerRevision;
    }

    public void updateFromRunner(String status, String buildError, Instant startedAt, Instant finishedAt, Long durationMillis) {
        this.status = status;
        this.buildError = clip(buildError, 4000);
        this.startedAt = startedAt;
        this.finishedAt = finishedAt;
        this.durationMillis = durationMillis;
    }

    public void failToStart(String message) {
        this.status = "ERROR";
        this.buildError = message;
        this.finishedAt = Instant.now();
    }

    @PrePersist
    protected void onCreate() { if (createdAt == null) createdAt = Instant.now(); }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public TestScenario getScenario() { return scenario; }
    public Requirement getRequirement() { return requirement; }
    public User getRequestedBy() { return requestedBy; }
    public String getRunnerExecutionId() { return runnerExecutionId; }
    public String getRunnerRevision() { return runnerRevision; }
    public String getStatus() { return status; }
    public String getBuildError() { return buildError; }
    public Instant getStartedAt() { return startedAt; }
    public Instant getFinishedAt() { return finishedAt; }
    public Long getDurationMillis() { return durationMillis; }
    public Instant getCreatedAt() { return createdAt; }

    private static String clip(String value, int maxLength) {
        if (value == null) return null;
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }
}
