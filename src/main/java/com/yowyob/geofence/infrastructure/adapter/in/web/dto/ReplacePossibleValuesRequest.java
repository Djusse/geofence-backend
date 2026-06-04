package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * Request payload to replace the full list of possible values.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record ReplacePossibleValuesRequest(
        @NotEmpty(message = "at least one possible value is required")
        @Valid
        @JsonProperty("values")
        List<Item> values
) {
    public record Item(
            @NotNull(message = "value cannot be null")
            @JsonProperty("value") String value,
            @JsonProperty("triggers_alert") Boolean triggersAlert
    ) {
        public boolean triggersAlertOrFalse() {
            return triggersAlert != null && triggersAlert;
        }
    }
}
