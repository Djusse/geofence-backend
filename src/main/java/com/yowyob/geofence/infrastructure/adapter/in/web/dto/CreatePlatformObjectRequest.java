package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.UUID;

/**
 * Request payload for registering a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record CreatePlatformObjectRequest(
        @NotBlank(message = "Object name cannot be blank")
        @JsonProperty("name")
        String name,

        @NotNull(message = "External identifier is required")
        @JsonProperty("external_identifier")
        UUID externalIdentifier
) {}
