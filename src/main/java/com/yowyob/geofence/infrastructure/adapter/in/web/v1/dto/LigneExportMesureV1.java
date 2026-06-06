package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;

/**
 * Single exported measurement row.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record LigneExportMesureV1(
        String id,
        String objetId,
        String objetNom,
        String parametreId,
        String parametreNom,
        String valeur,
        String unite,
        String statut,
        Instant timestamp,
        String appareilId
) {
}
