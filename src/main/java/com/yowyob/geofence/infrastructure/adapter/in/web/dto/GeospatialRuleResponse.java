package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Map;
import java.util.UUID;

/**
 * Aggregated response describing the geospatial rules configured on a parameter.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record GeospatialRuleResponse(
        @JsonProperty("circle_zone") Circle circleZone,
        @JsonProperty("polygon_zone") PolygonZone polygonZone,
        @JsonProperty("route") Route route
) {
    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Circle(
            @JsonProperty("id") UUID id,
            @JsonProperty("center") Map<String, Object> center,
            @JsonProperty("radius_meters") int radiusMeters,
            @JsonProperty("zone_rule_type") String zoneRuleType
    ) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record PolygonZone(
            @JsonProperty("id") UUID id,
            @JsonProperty("area") Map<String, Object> area,
            @JsonProperty("zone_rule_type") String zoneRuleType
    ) {}

    @JsonInclude(JsonInclude.Include.NON_NULL)
    public record Route(
            @JsonProperty("id") UUID id,
            @JsonProperty("name") String name,
            @JsonProperty("path") Map<String, Object> path,
            @JsonProperty("tolerance_meters") int toleranceMeters,
            @JsonProperty("active") boolean active
    ) {}
}
