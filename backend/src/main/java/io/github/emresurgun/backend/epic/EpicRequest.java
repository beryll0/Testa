package io.github.emresurgun.backend.epic;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

/**
 * Defines and validates epic create/update fields; the date range must cover every sprint that delivers
 * the epic's requirements.
 */
public record EpicRequest(
        @NotBlank @Size(max = 160) String title,
        @Size(max = 2000) String description,
        @NotNull @JsonProperty("start_date") LocalDate startDate,
        @NotNull @JsonProperty("end_date") LocalDate endDate
) {
}
