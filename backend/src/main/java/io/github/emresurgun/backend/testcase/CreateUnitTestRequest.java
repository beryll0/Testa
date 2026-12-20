package io.github.emresurgun.backend.testcase;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Validates metadata for registering an existing JUnit method in a project catalog. */
public record CreateUnitTestRequest(@NotBlank @Size(max = 200) String title,
                                    @Size(max = 2000) String description,
                                    @NotBlank @Size(max = 300) @JsonProperty("junit_id") String junitId) { }
