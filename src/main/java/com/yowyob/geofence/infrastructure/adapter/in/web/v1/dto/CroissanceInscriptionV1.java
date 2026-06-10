package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * Daily platform and individual registration counts for SuperAdmin charts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record CroissanceInscriptionV1(
        String date,
        long plateformes,
        long particuliers
) {
}
