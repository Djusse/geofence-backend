package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * Export result for {@code POST /v1/export/mesures}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ResultatExportV1(
        List<LigneExportMesureV1> mesures,
        long total,
        boolean tronque,
        int limiteAppliquee
) {
}
