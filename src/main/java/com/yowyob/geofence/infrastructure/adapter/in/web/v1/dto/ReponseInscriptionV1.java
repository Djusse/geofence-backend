package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * Registration acknowledgement (no JWT before email verification).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ReponseInscriptionV1(
        String message,
        boolean emailVerifie
) {
}
