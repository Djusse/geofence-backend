package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * GeoJSON Point for {@code /v1} geospatial responses.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PointGeoJsonV1(
        String type,
        List<Double> coordinates
) {
}
