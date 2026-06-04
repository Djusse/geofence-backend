package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request payload for updating platform details.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record UpdatePlatformRequest(
        @JsonProperty("description")
        String description
) {}
