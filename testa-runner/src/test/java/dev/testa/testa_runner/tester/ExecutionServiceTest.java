package dev.testa.testa_runner.tester;

import org.junit.jupiter.api.*;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.web.server.ResponseStatusException;

import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;

import static dev.testa.testa_runner.tester.Models.*;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ExecutionServiceTest {

    static final String A = "demo.OrderTest#one";
    static final String B = "demo.OrderTest#two";

    @TempDir
    Path dir;

    DemoRuntime demo;
    ExecutionService service;

    @BeforeEach
    void setup() throws Exception {

        demo = mock(DemoRuntime.class);

        when(demo.data()).thenReturn(dir);

        when(demo.catalog()).thenReturn(
            new Catalog(
                "rev",
                "READY",
                null,
                List.of(
                    new TestEntry(A, "One", null),
                    new TestEntry(B, "Two", null)
                )
            )
        );

        service = new ExecutionService(demo);
        service.restore();
    }

    @AfterEach
    void teardown() {
        service.shutdown();
    }

    @Test
    @DisplayName("Execution supports mixed results and idempotency")
    void completedCanContainFailuresAndIsIdempotent()
            throws Exception {

        when(demo.execute(anyString(), anyList()))
            .thenReturn(List.of(
                new TestResult(A, "PASSED", 2L, null, null),
                new TestResult(B, "FAILED", 3L, "assertion", "trace")
            ));

        var first = service.accept(
            new Request("r1", List.of(A, B))
        );

        var done = completed(first.executionId());

        assertEquals("COMPLETED", done.status());
        assertEquals("FAILED", done.tests().get(1).status());
        assertEquals("rev", done.revision());

        assertEquals(
            first.executionId(),
            service.accept(
                new Request("r1", List.of(B, A))
            ).executionId()
        );

        verify(demo, times(1))
            .execute(anyString(), anyList());

        assertEquals(
            409,
            assertThrows(
                ResponseStatusException.class,
                () -> service.accept(
                    new Request("r1", List.of(A))
                )
            ).getStatusCode().value()
        );
    }

    @Test
    @DisplayName("Rejects unknown tests and unavailable builds")
    void rejectsUnknownTestAndUnavailableBuild() {

        assertEquals(
            400,
            assertThrows(
                ResponseStatusException.class,
                () -> service.accept(
                    new Request("r2", List.of("unknown"))
                )
            ).getStatusCode().value()
        );

        when(demo.catalog()).thenReturn(
            new Catalog(
                "rev",
                "BUILD_FAILED",
                "compiler error",
                List.of()
            )
        );

        assertEquals(
            409,
            assertThrows(
                ResponseStatusException.class,
                () -> service.accept(
                    new Request("r3", List.of(A))
                )
            ).getStatusCode().value()
        );
    }

    @Test
    @DisplayName("Worker errors produce individual test results")
    void processErrorHasResultForEachRequestedId()
            throws Exception {

        when(demo.execute(anyString(), anyList()))
            .thenThrow(
                new java.io.IOException("worker error")
            );

        var done = completed(
            service.accept(
                new Request("r4", List.of(A, B))
            ).executionId()
        );

        assertEquals("ERROR", done.status());
        assertEquals(2, done.tests().size());

        assertTrue(
            done.tests().stream()
                .allMatch(t -> t.status().equals("ERROR"))
        );
    }

    @Test
    @DisplayName("Completed executions survive runner restart")
    void restoresCompletedExecutionAndRequestIndex()
            throws Exception {

        when(demo.execute(anyString(), anyList()))
            .thenReturn(List.of(
                new TestResult(A, "PASSED", 1L, null, null)
            ));

        var done = completed(
            service.accept(
                new Request("r5", List.of(A))
            ).executionId()
        );

        var restarted = new ExecutionService(demo);

        try {

            restarted.restore();

            assertEquals(
                done,
                restarted.get(done.executionId())
            );

            assertEquals(
                done.executionId(),
                restarted.accept(
                    new Request("r5", List.of(A))
                ).executionId()
            );

        } finally {
            restarted.shutdown();
        }
    }

    @Test
    @DisplayName("Interrupted executions are recovered as errors")
    void recoversInterruptedPersistedRuns()
            throws Exception {

        String id = UUID.randomUUID().toString();

        var s = new Stored(
            "old",
            List.of(A),
            new Execution(
                id,
                "RUNNING",
                "READY",
                null,
                "2026-12-20T00:00:00Z",
                null,
                null,
                List.of(
                    new TestResult(
                        A, "RUNNING", null, null, null
                    )
                ),
                "rev"
            )
        );

        Files.writeString(
            dir.resolve("executions").resolve(id + ".json"),
            tools.jackson.databind.json.JsonMapper
                .builder()
                .build()
                .writeValueAsString(s)
        );

        var restarted = new ExecutionService(demo);

        try {

            restarted.restore();

            assertEquals(
                "ERROR",
                restarted.get(id).status()
            );

            assertEquals(
                id,
                restarted.accept(
                    new Request("old", List.of(A))
                ).executionId()
            );

        } finally {
            restarted.shutdown();
        }
    }

    @Test
    @DisplayName("Rejects requests when execution queue is full")
    void rejectsFullQueue() throws Exception {

        CountDownLatch entered = new CountDownLatch(1);
        CountDownLatch release = new CountDownLatch(1);

        when(demo.execute(anyString(), anyList()))
            .thenAnswer(x -> {

                entered.countDown();

                release.await(10, TimeUnit.SECONDS);

                return List.of(
                    new TestResult(A, "PASSED", 1L, null, null)
                );
            });

        List<String> accepted = new ArrayList<>();

        try {

            accepted.add(
                service.accept(
                    new Request("q0", List.of(A))
                ).executionId()
            );

            assertTrue(
                entered.await(5, TimeUnit.SECONDS)
            );

            for (int i = 1; i <= 10; i++) {

                var queued = service.accept(
                    new Request("q" + i, List.of(A))
                );

                assertEquals("QUEUED", queued.status());

                accepted.add(queued.executionId());
            }

            assertEquals(
                429,
                assertThrows(
                    ResponseStatusException.class,
                    () -> service.accept(
                        new Request("q11", List.of(A))
                    )
                ).getStatusCode().value()
            );

        } finally {
            release.countDown();
        }

        for (String id : accepted) {

            assertEquals(
                "COMPLETED",
                completed(id).status()
            );
        }
    }

    private Execution completed(String id)
            throws InterruptedException {

        long end = System.nanoTime()
                + TimeUnit.SECONDS.toNanos(5);

        while (System.nanoTime() < end) {

            var e = service.get(id);

            if (Set.of("COMPLETED", "ERROR", "BUILD_FAILED")
                    .contains(e.status())) {

                return e;
            }

            Thread.sleep(20);
        }

        throw new AssertionError("Run timed out");
    }
}