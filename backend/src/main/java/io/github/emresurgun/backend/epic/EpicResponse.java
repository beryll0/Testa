package io.github.emresurgun.backend.epic;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

/**
 * Defines the epic JSON representation; the date range lets clients show which sprints an epic covers.
 */
public record EpicResponse(
        Long id,
        @JsonProperty("project_id") Long projectId,
        String code,
        String title,
        String description,
        @JsonProperty("start_date") LocalDate startDate,
        @JsonProperty("end_date") LocalDate endDate
) {
}
