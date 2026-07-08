package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * GeoJSON LineString for GPS track history.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record LigneGeoJsonV1(
        String type,
        List<List<Double>> coordinates
) {
}
