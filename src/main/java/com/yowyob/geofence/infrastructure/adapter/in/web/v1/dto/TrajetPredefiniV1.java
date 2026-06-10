package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * V1 DTO for a predefined route (trajectory monitoring).
 * The path uses GeoJSON LineString format: { type: "LineString", coordinates: [[lng,lat],...] }
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record TrajetPredefiniV1(
        UUID id,
        String nom,
        LigneV1 ligne,
        int toleranceMetres,
        boolean estActive,
        Instant createdAt,
        Instant updatedAt
) {

    /**
     * GeoJSON-compatible LineString wrapper.
     */
    public record LigneV1(
            String type,                  // Always "LineString"
            List<double[]> coordinates    // [[lng, lat], ...]
    ) {
    }
}
