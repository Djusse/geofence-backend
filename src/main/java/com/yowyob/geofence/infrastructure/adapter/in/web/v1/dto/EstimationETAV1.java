package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;

/**
 * Estimated time of arrival for a monitored object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record EstimationETAV1(
        String destination,
        double distanceRestanteMetres,
        double vitesseMoyenneKmh,
        Instant heureArriveeEstimee,
        double niveauConfiance,
        Instant calculeAt
) {
}
