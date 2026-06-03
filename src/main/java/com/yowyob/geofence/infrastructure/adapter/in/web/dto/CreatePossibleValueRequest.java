package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for adding a single possible value.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record CreatePossibleValueRequest(
        @NotBlank(message = "value cannot be blank")
        @JsonProperty("value")
        String value,

        @JsonProperty("triggers_alert")
        Boolean triggersAlert
) {
    public boolean triggersAlertOrFalse() {
        return triggersAlert != null && triggersAlert;
    }
}
