package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * V1 DTO for a circular geofence zone.
 * The centre uses GeoJSON Point format: { type: "Point", coordinates: [lng, lat] }
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record ZoneCercleV1(
        UUID id,
        String nom,
        CentrePointV1 centre,
        int rayonMetres,
        List<RegleZoneV1> regles,
        boolean estActive,
        Instant createdAt,
        Instant updatedAt
) {

    /**
     * GeoJSON-compatible Point wrapper.
     */
    public record CentrePointV1(
            String type,               // Always "Point"
            double[] coordinates       // [longitude, latitude]
    ) {
    }
}
