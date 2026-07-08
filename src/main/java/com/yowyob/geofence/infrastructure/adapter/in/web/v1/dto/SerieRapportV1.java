package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.List;

/**
 * Time series for a parameter inside a generated report.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record SerieRapportV1(
        String parametreId,
        String parametreNom,
        String unite,
        List<PointSerieRapportV1> points
) {
    public record PointSerieRapportV1(
            Instant timestamp,
            double valeur
    ) {
    }
}
