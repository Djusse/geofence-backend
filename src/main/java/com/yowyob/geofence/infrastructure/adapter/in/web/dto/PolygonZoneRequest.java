package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

/**
 * Request payload for configuring a polygonal zone rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record PolygonZoneRequest(
        @NotNull(message = "area (GeoJSON Polygon) is required")
        @JsonProperty("area") Map<String, Object> area,

        @NotNull(message = "zone_rule_type is required")
        @JsonProperty("zone_rule_type") ZoneRuleType zoneRuleType
) {}
