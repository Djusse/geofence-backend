package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;

/**
 * Login / refresh response for {@code /v1}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ReponseAuthentificationV1(
        UtilisateurV1 utilisateur,
        String token,
        Instant tokenExpireAt
) {
}
