package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * V1 DTO for a polygonal geofence zone.
 * The polygon uses GeoJSON Polygon format: { type: "Polygon", coordinates: [[[lng,lat],...]] }
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record ZonePolygoneV1(
        UUID id,
        String nom,
        PolygoneV1 polygone,
        List<RegleZoneV1> regles,
        boolean estActive,
        Instant createdAt,
        Instant updatedAt
) {

    /**
     * GeoJSON-compatible Polygon wrapper.
     */
    public record PolygoneV1(
            String type,                     // Always "Polygon"
            List<List<double[]>> coordinates // [[[lng, lat], ...]] — outer ring only
    ) {
    }
}
