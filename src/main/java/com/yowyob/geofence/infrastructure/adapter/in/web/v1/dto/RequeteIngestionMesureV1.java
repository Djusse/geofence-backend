package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Device measurement ingestion body for {@code POST /v1/mesures/{objetId}}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record RequeteIngestionMesureV1(
        UUID parametreId,
        String parametreNom,
        Object valeur,
        Instant timestamp,
        Map<String, Object> metadonnees
) {
}
