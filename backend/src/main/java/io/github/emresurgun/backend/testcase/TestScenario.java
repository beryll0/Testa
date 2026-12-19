package io.github.emresurgun.backend.testcase;

import io.github.emresurgun.backend.project.Project;
import io.github.emresurgun.backend.requirement.Requirement;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Groups independent unit tests that verify one requirement; managed through TestScenarioController. */
@Entity
@Table(name = "test_scenarios")
public class TestScenario {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "project_id", nullable = false)
    private Project project;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "requirement_id", nullable = false)
    private Requirement requirement;

    @Column(nullable = false, length = 200)
    private String title;

    @Column(length = 2000)
    private String description;

    protected TestScenario() { }

    public TestScenario(Project project, Requirement requirement, String title, String description) {
        this.project = project;
        this.requirement = requirement;
        this.title = title;
        this.description = description;
    }

    public void update(Requirement requirement, String title, String description) {
        this.requirement = requirement;
        this.title = title;
        this.description = description;
    }

    public Long getId() { return id; }
    public Project getProject() { return project; }
    public Requirement getRequirement() { return requirement; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
}
