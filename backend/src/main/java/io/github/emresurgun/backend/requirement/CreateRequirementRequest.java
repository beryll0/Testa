package io.github.emresurgun.backend.requirement;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * Validates the fields sent by the frontend when creating a requirement under an epic; the sprint is optional.
 */
public record CreateRequirementRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 4000) String description,
        @Size(max = 20) String priority,
        @Size(max = 4000) String criteria,
        @NotNull @JsonProperty("epic_id") Long epicId,
        @JsonProperty("sprint_id") Long sprintId
) {
}
