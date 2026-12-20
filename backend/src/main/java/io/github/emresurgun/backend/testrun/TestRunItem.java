package io.github.emresurgun.backend.testrun;

import io.github.emresurgun.backend.testcase.UnitTest;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

/** Stores the runner-reported outcome and diagnostics for one unit test in a run. */
@Entity
@Table(name = "test_run_items")
public class TestRunItem {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "test_run_id", nullable = false)
    private TestRun testRun;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "unit_test_id", nullable = false)
    private UnitTest unitTest;

    @Column(nullable = false, length = 30)
    private String status;

    @Column(name = "duration_millis")
    private Long durationMillis;

    @Column(length = 2000)
    private String message;

    @Column(name = "stack_trace", length = 8000)
    private String stackTrace;

    protected TestRunItem() { }

    public TestRunItem(TestRun testRun, UnitTest unitTest) {
        this.testRun = testRun;
        this.unitTest = unitTest;
        this.status = "QUEUED";
    }

    public void update(String status, Long durationMillis, String message, String stackTrace) {
        this.status = status;
        this.durationMillis = durationMillis;
        this.message = clip(message, 2000);
        this.stackTrace = clip(stackTrace, 8000);
    }

    private static String clip(String value, int maxLength) {
        if (value == null) return "";
        return value.length() <= maxLength ? value : value.substring(0, maxLength);
    }

    public Long getId() { return id; }
    public TestRun getTestRun() { return testRun; }
    public UnitTest getUnitTest() { return unitTest; }
    public String getStatus() { return status; }
    public Long getDurationMillis() { return durationMillis; }
    public String getMessage() { return message; }
    public String getStackTrace() { return stackTrace; }
}
