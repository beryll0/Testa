package io.github.emresurgun.backend.epic;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Defines the epic JSON representation; project and sprint IDs let clients display its required hierarchy.
 */
public record EpicResponse(
        Long id,
        @JsonProperty("project_id") Long projectId,
        @JsonProperty("sprint_id") Long sprintId,
        String code,
        String title,
        String description
) {
}
