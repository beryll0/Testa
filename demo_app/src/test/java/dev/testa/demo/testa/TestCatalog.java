package dev.testa.demo.testa;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import tools.jackson.databind.json.JsonMapper;

/**
 * Reads testa/test-catalog.json. The catalog is the single source of the
 * automationKey → requirementCode → JUnit test mapping that is synced to Testa.
 */
public record TestCatalog(int catalogVersion, String application, List<Requirement> requirements, List<Entry> tests) {

    public static final String RESOURCE = "testa/test-catalog.json";
    public static final String KEY_PREFIX = "DEMO-";
    public static final String REQUIREMENT_PREFIX = "FR-";

    public record Requirement(String code, String title) {
    }

    public record Entry(String automationKey, String requirementCode, String title, String type,
                        String testClass, String testMethod) {
    }

    public static TestCatalog load() {
        try (InputStream in = TestCatalog.class.getClassLoader().getResourceAsStream(RESOURCE)) {
            if (in == null) {
                throw new IllegalStateException(RESOURCE + " not found on the classpath");
            }
            return JsonMapper.builder().build().readValue(in, TestCatalog.class);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    public Map<String, Entry> byKey() {
        Map<String, Entry> map = new LinkedHashMap<>();
        tests.forEach(e -> map.put(e.automationKey(), e));
        return map;
    }
}
