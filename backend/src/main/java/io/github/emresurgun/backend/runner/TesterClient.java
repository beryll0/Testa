package io.github.emresurgun.backend.runner;

import tools.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;

/** Calls the separately hosted demo runner; it sends test IDs and receives build and JUnit results. */
@Component
public class TesterClient {
    private final ObjectMapper mapper;
    private final HttpClient httpClient;
    private final String baseUrl;
    private final String apiToken;

    public TesterClient(ObjectMapper mapper,
                        @Value("${app.tester.base-url:}") String baseUrl,
                        @Value("${app.tester.api-token:}") String apiToken) {
        this.mapper = mapper;
        this.httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(3)).build();
        this.baseUrl = baseUrl == null ? "" : baseUrl.trim().replaceAll("/+$", "");
        this.apiToken = apiToken == null ? "" : apiToken.trim();
    }

    public TesterCatalogResponse getCatalog() {
        ensureConfigured();
        return send("GET", "/api/v1/catalog", null, TesterCatalogResponse.class);
    }

    public TesterExecutionAccepted startExecution(String requestId, List<String> testIds) {
        ensureConfigured();
        return send("POST", "/api/v1/executions", new TesterExecutionRequest(requestId, testIds), TesterExecutionAccepted.class);
    }

    public TesterExecutionResponse getExecution(String executionId) {
        ensureConfigured();
        return send("GET", "/api/v1/executions/" + executionId, null, TesterExecutionResponse.class);
    }

    private <T> T send(String method, String path, Object body, Class<T> responseType) {
        try {
            HttpRequest.Builder request = HttpRequest.newBuilder(URI.create(baseUrl + path))
                    .timeout(Duration.ofSeconds(10)).header("Accept", "application/json");
            if (!apiToken.isBlank()) request.header("Authorization", "Bearer " + apiToken);
            if (body == null) {
                request.method(method, HttpRequest.BodyPublishers.noBody());
            } else {
                request.header("Content-Type", "application/json")
                        .method(method, HttpRequest.BodyPublishers.ofString(mapper.writeValueAsString(body)));
            }
            HttpResponse<String> response = httpClient.send(request.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                        "Tester service returned HTTP " + response.statusCode());
            }
            return mapper.readValue(response.body(), responseType);
        } catch (ResponseStatusException exception) {
            throw exception;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Request to tester service was interrupted");
        } catch (IOException | IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Tester service is unavailable or returned an invalid response");
        }
    }

    private void ensureConfigured() {
        if (baseUrl.isBlank()) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Tester service URL is not configured");
        }
    }
}
