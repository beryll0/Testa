package io.github.emresurgun.backend.requirement;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Defines the requirement JSON shape consumed by frontend lists and detail pages.
 */
public record RequirementResponse(
        Long id,
        @JsonProperty("epic_id") Long epicId,
        @JsonProperty("sprint_id") Long sprintId,
        String code,
        String title,
        String description,
        String priority,
        String criteria
) {
}
