package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * V1 DTO for dynamic threshold rule (SEUIL_DYNAMIQUE).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record SeuilDynamiqueV1(
        String type,                       // Always "SEUIL_DYNAMIQUE"
        UUID id,
        UUID parametreId,
        List<PlageHoraireV1> plagesHoraires,
        String severite,                   // "avertissement" | "critique"
        boolean estActif,
        Instant createdAt,
        Instant updatedAt
) {
}
