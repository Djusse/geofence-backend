package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for updating a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record UpdatePlatformObjectRequest(
        @NotBlank(message = "Object name cannot be blank")
        @JsonProperty("name")
        String name
) {}
