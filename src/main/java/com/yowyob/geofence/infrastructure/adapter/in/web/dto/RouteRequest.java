package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Request payload for configuring a predefined route.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record RouteRequest(
        @NotBlank(message = "name is required")
        @JsonProperty("name") String name,

        @NotNull(message = "path (GeoJSON LineString) is required")
        @JsonProperty("path") Map<String, Object> path,

        @NotNull(message = "tolerance_meters is required")
        @JsonProperty("tolerance_meters") Integer toleranceMeters,

        @JsonProperty("active") Boolean active
) {
    public boolean activeOrTrue() {
        return active == null || active;
    }
}
