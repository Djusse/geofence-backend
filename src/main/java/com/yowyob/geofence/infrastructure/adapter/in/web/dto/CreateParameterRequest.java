package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for creating an object parameter.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record CreateParameterRequest(
        @NotBlank(message = "Parameter name cannot be blank")
        @JsonProperty("name")
        String name,

        @NotBlank(message = "Last value cannot be blank")
        @JsonProperty("last_value")
        String lastValue
) {}
