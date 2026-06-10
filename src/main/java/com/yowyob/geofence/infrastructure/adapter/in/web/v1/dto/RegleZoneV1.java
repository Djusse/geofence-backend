package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * V1 DTO for a geospatial zone rule (ENTREE or SORTIE).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record RegleZoneV1(
        String type,       // "ENTREE" | "SORTIE"
        String action,     // Always "ALERTE"
        String severite    // "avertissement" | "critique"
) {
}
