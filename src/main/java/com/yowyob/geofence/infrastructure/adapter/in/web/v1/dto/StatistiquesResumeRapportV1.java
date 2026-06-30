package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * Report summary statistics.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record StatistiquesResumeRapportV1(
        long nombreMesures,
        long nombreAlertes,
        long objetsConcernes,
        Double moyenne,
        Double minimum,
        Double maximum
) {
}
