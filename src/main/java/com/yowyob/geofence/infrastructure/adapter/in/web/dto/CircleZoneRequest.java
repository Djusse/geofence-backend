package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Request payload for configuring a circular zone rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record CircleZoneRequest(
        @NotNull(message = "center (GeoJSON Point) is required")
        @JsonProperty("center") Map<String, Object> center,

        @NotNull(message = "radius_meters is required")
        @JsonProperty("radius_meters") Integer radiusMeters,

        @NotNull(message = "zone_rule_type is required")
        @JsonProperty("zone_rule_type") ZoneRuleType zoneRuleType
) {}
