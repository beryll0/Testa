package io.github.emresurgun.backend.sprint;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

/**
 * Defines the sprint JSON representation used by the frontend and project model API.
 */
public record SprintResponse(
        Long id,
        @JsonProperty("project_id") Long projectId,
        String name,
        String goal,
        @JsonProperty("start_date") LocalDate startDate,
        @JsonProperty("end_date") LocalDate endDate,
        String status
) {
}
