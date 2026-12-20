package dev.testa.testa_runner.tester;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import dev.testa.testa_runner.tester.Models.Catalog;
import dev.testa.testa_runner.tester.Models.TestEntry;
import dev.testa.testa_runner.tester.Models.TestResult;
import tools.jackson.databind.json.JsonMapper;

import java.io.*;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;
import java.util.concurrent.TimeUnit;

@Service
public class DemoRuntime {

    private final Path source;
    private final Path data;
    private final Path workspace;

    private final JsonMapper json =
            JsonMapper.builder().build();

    private volatile Catalog catalog =
            new Catalog(null, "BUILDING", null, List.of());

    private String classpath;

    public DemoRuntime(
            @Value("${tester.demo-path}") String source,
            @Value("${tester.data-path}") String data) {

        this.source = Path.of(source)
                .toAbsolutePath().normalize();

        this.data = Path.of(data)
                .toAbsolutePath().normalize();

        this.workspace = this.data.resolve("demo-build");
    }

    public Catalog catalog() {
        return catalog;
    }

    public Path data() {
        return data;
    }

    public void build() {

        String revision = null;

        try {

            Files.createDirectories(data);

            if (workspace.startsWith(source)
                    || source.startsWith(workspace)) {

                throw new IOException(
                    "Runner workspace must be separate from demo source."
                );
            }

            if (Files.exists(workspace)) {

                try (var walk = Files.walk(workspace)) {

                    for (Path p : walk
                            .sorted(Comparator.reverseOrder())
                            .toList()) {

                        Files.delete(p);
                    }
                }
            }

            Files.createDirectories(workspace);

            for (String name : List.of(
                    "pom.xml",
                    "mvnw",
                    "mvnw.cmd",
                    ".mvn",
                    "src")) {

                copy(
                    source.resolve(name),
                    workspace.resolve(name)
                );
            }

            revision = revision();
            installWorker();

            catalog = new Catalog(
                revision,
                "BUILDING",
                null,
                List.of()
            );

            Path log = data.resolve("build.log");

            List<String> command = new ArrayList<>();

            if (isWindows()) {

                command.addAll(List.of(
                    "cmd.exe", "/d", "/c", "mvnw.cmd"
                ));

            } else {

                command.addAll(List.of(
                    "sh", "./mvnw"
                ));
            }

            command.addAll(List.of(
                "-B",
                "-ntp",
                "test-compile",
                "org.apache.maven.plugins:maven-dependency-plugin:3.8.1:build-classpath",
                "-DincludeScope=test",
                "-Dmdep.outputFile=target/testa-classpath.txt"
            ));

            if (run(command, log, 600) != 0) {

                throw new IOException(
                    "Maven build failed:\n" + tail(log, 6000)
                );
            }

            Path base = workspace.resolve("target");

            classpath =
                base.resolve("test-classes")
                + File.pathSeparator
                + base.resolve("classes")
                + File.pathSeparator
                + Files.readString(
                    base.resolve("testa-classpath.txt")
                ).strip();

            Path output = data.resolve("catalog.json");

            Files.deleteIfExists(output);

            if (run(
                    worker("discover", output, null),
                    data.resolve("discovery.log"),
                    60) != 0) {

                throw new IOException(
                    "JUnit discovery failed:\n"
                    + tail(data.resolve("discovery.log"), 6000)
                );
            }

            List<TestEntry> tests = List.of(
                json.readValue(
                    Files.readString(output),
                    TestEntry[].class
                )
            );

            catalog = new Catalog(
                revision,
                "READY",
                null,
                tests
            );

        } catch (Exception e) {

            if (e instanceof InterruptedException) {
                Thread.currentThread().interrupt();
            }

            catalog = new Catalog(
                revision,
                "BUILD_FAILED",
                limit(e.getMessage(), 8000),
                List.of()
            );
        }
    }

    public List<TestResult> execute(
            String id,
            List<String> keys) throws Exception {

        if (!"READY".equals(catalog.buildStatus())) {
            throw new IllegalStateException(
                "Demo build is not ready."
            );
        }

        Set<String> knownIds = new HashSet<>();

        for (TestEntry test : catalog.tests()) {
            knownIds.add(test.testId());
        }

        if (keys == null || keys.isEmpty()
                || !knownIds.containsAll(keys)) {

            throw new IllegalArgumentException(
                "Unknown or empty test selection."
            );
        }

        Path dir = data.resolve("runs")
                .resolve(UUID.fromString(id).toString());

        Files.createDirectories(dir);

        Path selection = dir.resolve("selection.json");
        Path output = dir.resolve("results.json");

        Files.writeString(
            selection,
            json.writeValueAsString(keys)
        );

        Files.deleteIfExists(output);

        int code = run(
            worker("execute", output, selection),
            dir.resolve("worker.log"),
            300
        );

        if (code != 0) {

            throw new IOException(
                "JUnit worker failed (" + code + "): "
                + tail(dir.resolve("worker.log"), 6000)
            );
        }

        List<TestResult> reported = List.of(
            json.readValue(
                Files.readString(output),
                TestResult[].class
            )
        );

        Map<String, TestResult> byId = new HashMap<>();

        for (TestResult result : reported) {

            if (!keys.contains(result.testId())
                    || byId.putIfAbsent(
                        result.testId(), result
                    ) != null) {

                throw new IOException(
                    "Unexpected or duplicate result ID"
                );
            }

            if (!Set.of(
                    "PASSED",
                    "FAILED",
                    "SKIPPED",
                    "ERROR"
                ).contains(result.status())) {

                throw new IOException(
                    "Unexpected test status"
                );
            }
        }

        if (byId.size() != keys.size()) {

            throw new IOException(
                "Incomplete JUnit report"
            );
        }

        return keys.stream()
                .map(byId::get)
                .toList();
    }

    private List<String> worker(
            String mode,
            Path output,
            Path input) {

        Path java = Path.of(
            System.getProperty("java.home"),
            "bin",
            isWindows() ? "java.exe" : "java"
        );

        List<String> args = new ArrayList<>(List.of(
            java.toString(),
            "-cp",
            classpath,
            "dev.testa.demo.tester.TesterWorker",
            mode,
            output.toString()
        ));

        if (input != null) {
            args.add(input.toString());
        }

        return args;
    }

    private int run(
            List<String> command,
            Path log,
            int timeoutSeconds) throws Exception {

        Files.createDirectories(log.getParent());

        ProcessBuilder pb = new ProcessBuilder(command)
                .directory(workspace.toFile())
                .redirectErrorStream(true)
                .redirectOutput(log.toFile());

        pb.environment().remove("TESTER_API_TOKEN");

        Process process = pb.start();

        try {

            if (!process.waitFor(
                    timeoutSeconds,
                    TimeUnit.SECONDS)) {

                throw new IOException(
                    "Process timed out after "
                    + timeoutSeconds + " seconds"
                );
            }

            return process.exitValue();

        } finally {

            if (process.isAlive()) {

                process.descendants()
                        .forEach(ProcessHandle::destroyForcibly);

                process.destroyForcibly();

                process.waitFor(5, TimeUnit.SECONDS);
            }
        }
    }
         
       private void installWorker() throws IOException {

    Path workerDirectory = workspace.resolve(
        "src/test/java/dev/testa/demo/tester"
    );

    Files.createDirectories(workerDirectory);

    for (String name : List.of(
            "TesterWorker.java",
            "TestDescription.java")) {

        String resource = "/worker/" + name + ".txt";

        try (InputStream input =
                DemoRuntime.class.getResourceAsStream(resource)) {

            if (input == null) {

                throw new IOException(
                    "Missing bundled worker resource: " + resource
                );
            }

            Files.copy(
                input,
                workerDirectory.resolve(name),
                StandardCopyOption.REPLACE_EXISTING
            );
        }
    }
}





    private static boolean isWindows() {

        return System.getProperty("os.name")
                .toLowerCase(Locale.ROOT)
                .startsWith("windows");
    }

    private static void copy(
            Path src,
            Path dst) throws IOException {

        if (!Files.exists(src)) {

            throw new IOException(
                "Missing demo build input: "
                + src.getFileName()
            );
        }

        try (var walk = Files.walk(src)) {

            for (Path p : walk.toList()) {

                if (Files.isSymbolicLink(p)) {

                    throw new IOException(
                        "Symbolic links are not supported."
                    );
                }

                Path target = dst.resolve(
                    src.relativize(p)
                );

                if (Files.isDirectory(p)) {

                    Files.createDirectories(target);

                } else {

                    Files.createDirectories(
                        target.getParent()
                    );

                    Files.copy(p, target);
                }
            }
        }
    }

    private String revision() throws Exception {

        MessageDigest digest =
                MessageDigest.getInstance("SHA-256");

        try (var walk = Files.walk(workspace)) {

            for (Path p : walk
                    .filter(Files::isRegularFile)
                    .sorted()
                    .toList()) {

                digest.update(
                    workspace.relativize(p)
                        .toString()
                        .replace('\\', '/')
                        .getBytes(
                            java.nio.charset.StandardCharsets.UTF_8
                        )
                );

                digest.update((byte) 0);

                digest.update(Files.readAllBytes(p));

                digest.update((byte) 0);
            }
        }

        return "sha256:"
                + HexFormat.of().formatHex(digest.digest());
    }

    static String limit(String s, int max) {

        return s == null
                ? null
                : s.substring(0, Math.min(s.length(), max));
    }

    private static String tail(
            Path file,
            int max) throws IOException {

        if (!Files.exists(file)) {
            return "(no output)";
        }

        try (var raf = new RandomAccessFile(
                file.toFile(), "r")) {

            int n = (int) Math.min(
                raf.length(),
                max * 4L
            );

            raf.seek(raf.length() - n);

            byte[] bytes = new byte[n];

            raf.readFully(bytes);

            String s = new String(
                bytes,
                java.nio.charset.StandardCharsets.UTF_8
            );

            return s.substring(
                Math.max(0, s.length() - max)
            );
        }
    }
}