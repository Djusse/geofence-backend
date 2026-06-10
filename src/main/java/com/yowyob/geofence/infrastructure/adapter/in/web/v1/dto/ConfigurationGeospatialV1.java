package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.fasterxml.jackson.annotation.JsonInclude;

import java.util.List;

/**
 * V1 DTO for geospatial parameter configuration.
 * Contains all zones and routes defined for this parameter.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record ConfigurationGeospatialV1(
        List<ZoneCercleV1> zonesCercle,
        List<ZonePolygoneV1> zonesPolygone,
        TrajetPredefiniV1 trajetPredefini    // Only one route per parameter
) {
}
