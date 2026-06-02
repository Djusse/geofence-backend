package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request payload for creating a platform.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record CreatePlatformRequest(
        @NotNull(message = "Developer ID is required")
        @JsonProperty("developer_id")
        UUID developerId,

        @NotBlank(message = "Platform name cannot be blank")
        @JsonProperty("name")
        String name,

        @JsonProperty("description")
        String description
) {}
