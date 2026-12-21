package dev.testa.testa_runner.tester;

import org.springframework.stereotype.Service;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;

import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;

import tools.jackson.databind.json.JsonMapper;

import java.nio.file.*;
import java.io.IOException;
import java.time.Instant;
import java.util.*;
import java.util.concurrent.*;

import static dev.testa.testa_runner.tester.Models.*;

@Service
public class ExecutionService {

    private final DemoRuntime demo;

    private final JsonMapper json =
            JsonMapper.builder().build();

    private final Map<String, Stored> records =
            new ConcurrentHashMap<>();

    private final Map<String, String> requestIndex =
            new HashMap<>();

    private final ExecutorService executor =
            new ThreadPoolExecutor(
                1,
                1,
                0L,
                TimeUnit.MILLISECONDS,
                new ArrayBlockingQueue<>(10),
                new ThreadPoolExecutor.AbortPolicy()
            );

    private final ExecutorService builder =
            Executors.newSingleThreadExecutor();

    public ExecutionService(DemoRuntime demo) {
        this.demo = demo;
    }

    @PostConstruct
    void restore() throws IOException {

        Path dir = demo.data().resolve("executions");

        Files.createDirectories(dir);

        try (var list = Files.list(dir)) {

            for (Path path : list
                    .filter(p -> p.toString().endsWith(".json"))
                    .toList()) {

                Stored s = json.readValue(
                    Files.readString(path),
                    Stored.class
                );

                Execution e = s.execution();

                if (Set.of("QUEUED", "RUNNING")
                        .contains(e.status())) {

                    e = new Execution(
                        e.executionId(),
                        "ERROR",
                        e.buildStatus(),
                        e.buildError(),
                        e.startedAt(),
                        Instant.now().toString(),
                        null,
                        failure(
                            s.testIds(),
                            "Runner restarted before completion"
                        ),
                        e.revision()
                    );

                    s = new Stored(
                        s.requestId(),
                        s.testIds(),
                        e
                    );

                    persist(s);
                }

                if (requestIndex.putIfAbsent(
                        s.requestId(),
                        e.executionId()) != null) {

                    throw new IOException(
                        "Duplicate persisted request ID"
                    );
                }

                records.put(e.executionId(), s);
            }
        }
    }

    @EventListener(ApplicationReadyEvent.class)
    void startBuild() {

        builder.submit(demo::build);
    }

    public synchronized Accepted accept(Request req) {

        if (req == null
                || req.requestId() == null
                || req.requestId().isBlank()
                || req.requestId().length() > 200
                || req.testIds() == null
                || req.testIds().isEmpty()
                || req.testIds().size() > 1000
                || req.testIds().stream().anyMatch(
                    k -> k == null || k.isBlank()
                )) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Invalid requestId or testIds"
            );
        }

        List<String> keys = List.copyOf(
            new LinkedHashSet<>(req.testIds())
        );

        String existing = requestIndex.get(
            req.requestId()
        );

        if (existing != null) {

            Stored old = records.get(existing);

            if (!new HashSet<>(old.testIds())
                    .equals(new HashSet<>(keys))) {

                throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "requestId already used with different tests"
                );
            }

            return new Accepted(
                existing,
                old.execution().status()
            );
        }

        Catalog cat = demo.catalog();

        if (!"READY".equals(cat.buildStatus())) {

            throw new ResponseStatusException(
                HttpStatus.CONFLICT,
                "Build is " + cat.buildStatus()
            );
        }

        Set<String> allowed = new HashSet<>();

        cat.tests().forEach(
            t -> allowed.add(t.testId())
        );

        if (!allowed.containsAll(keys)) {

            throw new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                "Unknown testId"
            );
        }

        String id = UUID.randomUUID().toString();

        Execution e = new Execution(
            id,
            "QUEUED",
            cat.buildStatus(),
            cat.buildError(),
            null,
            null,
            null,
            pending(keys, "QUEUED"),
            cat.revision()
        );

        Stored s = new Stored(
            req.requestId(),
            keys,
            e
        );

        try {

            persist(s);

        } catch (IOException ex) {

            throw new ResponseStatusException(
                HttpStatus.INTERNAL_SERVER_ERROR,
                "Cannot persist execution",
                ex
            );
        }

        records.put(id, s);
        requestIndex.put(req.requestId(), id);

        try {

            executor.submit(() -> execute(s));

        } catch (RejectedExecutionException ex) {

            records.remove(id);
            requestIndex.remove(req.requestId());

            try {

                Files.deleteIfExists(file(id));

            } catch (IOException io) {

                throw new ResponseStatusException(
                    HttpStatus.INTERNAL_SERVER_ERROR,
                    "Cannot remove rejected execution",
                    io
                );
            }

            throw new ResponseStatusException(
                HttpStatus.TOO_MANY_REQUESTS,
                "Execution queue full"
            );
        }

        return new Accepted(id, "QUEUED");
    }

    public Execution get(String id) {

        Stored s = records.get(id);

        if (s == null) {

            throw new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Unknown executionId"
            );
        }

        return s.execution();
    }

    private void execute(Stored s) {

        Execution initial = s.execution();

        String id = initial.executionId();

        String start = Instant.now().toString();

        long ns = System.nanoTime();

        try {

            Catalog build = demo.catalog();

            if (!"READY".equals(build.buildStatus())) {

                String reason = build.buildError() == null
                        ? "Build not ready"
                        : build.buildError();

                update(s, new Execution(
                    id,
                    "BUILD_FAILED",
                    build.buildStatus(),
                    build.buildError(),
                    start,
                    Instant.now().toString(),
                    elapsed(ns),
                    failure(
                        s.testIds(),
                        DemoRuntime.limit(reason, 2000)
                    ),
                    initial.revision()
                ));

                return;
            }

            update(s, new Execution(
                id,
                "RUNNING",
                "READY",
                null,
                start,
                null,
                null,
                pending(s.testIds(), "RUNNING"),
                initial.revision()
            ));

            List<TestResult> results =
                    demo.execute(id, s.testIds());

            update(s, new Execution(
                id,
                "COMPLETED",
                "READY",
                null,
                start,
                Instant.now().toString(),
                elapsed(ns),
                results,
                initial.revision()
            ));

        } catch (Exception e) {

            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            Execution failed = new Execution(
                id,
                "ERROR",
                "READY",
                null,
                start,
                Instant.now().toString(),
                elapsed(ns),
                failure(
                    s.testIds(),
                    DemoRuntime.limit(e.toString(), 2000)
                ),
                initial.revision()
            );

            try {

                update(s, failed);

            } catch (IOException io) {

                records.put(
                    id,
                    new Stored(
                        s.requestId(),
                        s.testIds(),
                        failed
                    )
                );

                System.err.println(
                    "Cannot persist execution "
                    + id + ": " + io.getMessage()
                );
            }
        }
    }

    private void update(
            Stored s,
            Execution e) throws IOException {

        Stored next = new Stored(
            s.requestId(),
            s.testIds(),
            e
        );

        persist(next);

        records.put(e.executionId(), next);
    }

    private Path file(String id) {

        return demo.data()
                .resolve("executions")
                .resolve(
                    UUID.fromString(id).toString() + ".json"
                );
    }

    private void persist(Stored s) throws IOException {

        Path path = file(
            s.execution().executionId()
        );

        Path tmp = path.resolveSibling(
            path.getFileName() + ".tmp"
        );

        Files.writeString(
            tmp,
            json.writeValueAsString(s)
        );

        try {

            Files.move(
                tmp,
                path,
                StandardCopyOption.ATOMIC_MOVE,
                StandardCopyOption.REPLACE_EXISTING
            );

        } catch (AtomicMoveNotSupportedException ex) {

            Files.move(
                tmp,
                path,
                StandardCopyOption.REPLACE_EXISTING
            );
        }
    }

    private static long elapsed(long ns) {

        return TimeUnit.NANOSECONDS.toMillis(
            System.nanoTime() - ns
        );
    }

    private static List<TestResult> pending(
            List<String> ids,
            String status) {

        return ids.stream()
                .map(k -> new TestResult(
                    k,
                    status,
                    null,
                    null,
                    null
                ))
                .toList();
    }

    private static List<TestResult> failure(
            List<String> ids,
            String msg) {

        return ids.stream()
                .map(k -> new TestResult(
                    k,
                    "ERROR",
                    null,
                    msg,
                    null
                ))
                .toList();
    }

    @PreDestroy
    void shutdown() {

        builder.shutdownNow();
        executor.shutdownNow();
    }
}