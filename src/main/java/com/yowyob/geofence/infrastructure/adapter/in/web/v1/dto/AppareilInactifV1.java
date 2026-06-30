package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Inactive device row for OrgAdmin dashboards.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record AppareilInactifV1(
        UUID id,
        String nom,
        UUID objetId,
        String objetNom,
        UUID utilisateurId,
        Instant derniereMesureAt,
        Instant inactifDepuis
) {
}
