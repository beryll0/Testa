package io.github.emresurgun.backend.testcase;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.util.List;

/** Validates a requirement-owned scenario and its unassigned unit-test IDs. */
public record CreateTestScenarioRequest(@NotBlank @Size(max = 200) String title,
                                        @Size(max = 2000) String description,
                                        @NotNull @JsonProperty("requirement_id") Long requirementId,
                                        @NotEmpty @JsonProperty("unit_test_ids") List<Long> unitTestIds) { }
