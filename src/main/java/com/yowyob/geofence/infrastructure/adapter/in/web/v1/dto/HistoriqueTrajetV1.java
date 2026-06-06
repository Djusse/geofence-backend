package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;
import java.util.UUID;

/**
 * GPS track history for a monitored object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record HistoriqueTrajetV1(
        UUID parametreId,
        UUID objetId,
        LigneGeoJsonV1 ligne,
        List<PointHistoriqueV1> points
) {
}
