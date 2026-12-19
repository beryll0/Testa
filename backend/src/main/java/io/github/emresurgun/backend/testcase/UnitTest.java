package io.github.emresurgun.backend.testcase;

import io.github.emresurgun.backend.project.Project;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

/** Stores a registered JUnit test method; managed through UnitTestController and grouped by a scenario. */
@Entity
@Table(name = "unit_tests", uniqueConstraints = @UniqueConstraint(name = "uk_unit_tests_project_junit_id", columnNames = {"project_id", "junit_id"}))
public class UnitTest {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scenario_id")
    private TestScenario scenario;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    @Column(name = "junit_id", nullable = false, length = 300)
    private String junitId;

    protected UnitTest() { }

    public UnitTest(Project project, String title, String description, String junitId) {
        this.project = project;
        this.title = title;
        this.description = description;
        this.junitId = junitId;
    }

    public void update(String title, String description, String junitId) {
        this.title = title;
        this.description = description;
        this.junitId = junitId;
    }

    public void assignTo(TestScenario scenario) { this.scenario = scenario; }
    public Long getId() { return id; }
    public Project getProject() { return project; }
    public TestScenario getScenario() { return scenario; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getJunitId() { return junitId; }
}
