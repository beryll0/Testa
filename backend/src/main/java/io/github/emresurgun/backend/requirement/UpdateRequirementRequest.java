package io.github.emresurgun.backend.requirement;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Validates editable requirement details; the parent epic remains fixed during an update, and a null
 * sprint ID takes the requirement out of its sprint.
 */
public record UpdateRequirementRequest(
        @NotBlank @Size(max = 200) String title,
        @Size(max = 4000) String description,
        @Size(max = 20) String priority,
        @Size(max = 4000) String criteria,
        @JsonProperty("sprint_id") Long sprintId
) {
}
