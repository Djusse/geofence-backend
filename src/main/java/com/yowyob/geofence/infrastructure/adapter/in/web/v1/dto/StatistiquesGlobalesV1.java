package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * SuperAdmin global platform statistics.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record StatistiquesGlobalesV1(
        long plateformesActives,
        long particuliersActifs,
        long objetsSurveilles,
        long mesuresAujourdhui,
        long alertesAujourdhui,
        long comptesSuspendus,
        List<CroissanceInscriptionV1> croissanceInscriptions30j,
        List<TendanceJournaliereV1> volumeMesures30j,
        List<RepartitionPlanV1> repartitionPlans
) {
}
