package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * Current subscription usage counters.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record UtilisationAbonnementV1(
        long objets,
        long parametres,
        long appareils,
        long alertesAujourdhui,
        long appelsApiAujourdhui
) {
}
