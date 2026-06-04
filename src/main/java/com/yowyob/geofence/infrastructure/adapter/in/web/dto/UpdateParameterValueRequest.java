package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for updating a parameter last value.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record UpdateParameterValueRequest(
        @NotBlank(message = "Last value cannot be blank")
        @JsonProperty("last_value")
        String lastValue
) {}
