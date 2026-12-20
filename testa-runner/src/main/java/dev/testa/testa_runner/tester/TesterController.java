package dev.testa.testa_runner.tester;

import org.springframework.http.HttpStatus;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import static dev.testa.testa_runner.tester.Models.*;

@RestController
@RequestMapping("/api/v1")
public class TesterController {

    private final DemoRuntime demo;

    private final ExecutionService executionService;

    public TesterController(
            DemoRuntime demo,
            ExecutionService executionService) {

        this.demo = demo;
        this.executionService = executionService;
    }

    @GetMapping("/catalog")
    public Catalog catalog() {

        return demo.catalog();
    }

    @PostMapping("/executions")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public Accepted execute(@RequestBody Request request) {

        return executionService.accept(request);
    }

    @GetMapping("/executions/{executionId}")
    public Execution get(
            @PathVariable("executionId") String executionId) {

        return executionService.get(executionId);
    }
}