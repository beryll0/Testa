package dev.testa.testa_runner.tester;

import org.junit.jupiter.api.*;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import java.util.List;

import static dev.testa.testa_runner.tester.Models.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

class TesterControllerTest {

    DemoRuntime demo;
    ExecutionService service;
    MockMvc mvc;

    @BeforeEach
    void setup() {

        demo = mock(DemoRuntime.class);

        service = mock(ExecutionService.class);

        mvc = MockMvcBuilders
            .standaloneSetup(
                new TesterController(demo, service)
            )
            .addFilters(
                new TesterTokenFilter("test-only-token")
            )
            .build();
    }

    @Test
    @DisplayName("Rejects unauthorized requests")
    void unauthorizedRequestRejected()
            throws Exception {

        mvc.perform(
            get("/api/v1/catalog")
        ).andExpect(
            status().isUnauthorized()
        );

        mvc.perform(
            get("/api/v1/catalog")
                .header(
                    "Authorization",
                    "Bearer wrong-token"
                )
        ).andExpect(
            status().isUnauthorized()
        );

        verifyNoInteractions(demo);
    }

    @Test
    @DisplayName("Catalog exposes build failures")
    void buildFailureVisible() throws Exception {

        when(demo.catalog()).thenReturn(
            new Catalog(
                "rev",
                "BUILD_FAILED",
                "compiler error",
                List.of()
            )
        );

        mvc.perform(
            get("/api/v1/catalog")
                .header(
                    "Authorization",
                    "Bearer test-only-token"
                )
        )
        .andExpect(status().isOk())
        .andExpect(
            jsonPath("$.buildStatus").value("BUILD_FAILED")
        )
        .andExpect(
            jsonPath("$.buildError").value("compiler error")
        );
    }

    @Test
    @DisplayName("Accepts valid execution requests")
    void acceptsExecution() throws Exception {

        when(service.accept(any(Request.class)))
            .thenReturn(
                new Accepted("id", "QUEUED")
            );

        mvc.perform(
            post("/api/v1/executions")
                .header(
                    "Authorization",
                    "Bearer test-only-token"
                )
                .contentType("application/json")
                .content("""
                    {
                        "requestId": "r",
                        "testIds": ["demo.Test#method"]
                    }
                    """)
        )
        .andExpect(status().isAccepted())
        .andExpect(
            jsonPath("$.executionId").value("id")
        )
        .andExpect(
            jsonPath("$.status").value("QUEUED")
        );
    }
}