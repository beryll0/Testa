package io.github.emresurgun.backend.sprint;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Defines and validates sprint create/update fields; deserialized by SprintController.
 */
public record SprintRequest(
        @NotBlank @Size(max = 120) String name,
        @Size(max = 2000) String goal,
        @NotNull @JsonProperty("start_date") LocalDate startDate,
        @NotNull @JsonProperty("end_date") LocalDate endDate,
        @Size(max = 20) String status
) {
}
