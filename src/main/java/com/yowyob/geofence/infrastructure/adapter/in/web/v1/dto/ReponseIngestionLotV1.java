package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;
import java.util.UUID;

/**
 * Batch ingestion response for {@code POST /v1/mesures/{objetId}/lot}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ReponseIngestionLotV1(
        int accepte,
        int alertesDeclenchees,
        List<EchecIngestionV1> echecs
) {
    public record EchecIngestionV1(
            UUID parametreId,
            String parametreNom,
            String message
    ) {
    }
}
