package io.github.emresurgun.backend.epic;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Defines and validates epic create/update fields; the required sprint ID prevents unassigned epics.
 */
public record EpicRequest(
        @NotBlank @Size(max = 160) String title,
        @Size(max = 2000) String description,
        @NotNull @JsonProperty("sprint_id") Long sprintId
) {
}
