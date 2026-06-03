package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for renaming a parameter.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record UpdateParameterNameRequest(
        @NotBlank(message = "Parameter name cannot be blank")
        @JsonProperty("name")
        String name
) {}
