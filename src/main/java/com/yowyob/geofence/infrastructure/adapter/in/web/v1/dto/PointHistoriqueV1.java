package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;

/**
 * A single point on a GPS track with its timestamp.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PointHistoriqueV1(
        PointGeoJsonV1 position,
        Instant timestamp
) {
}
