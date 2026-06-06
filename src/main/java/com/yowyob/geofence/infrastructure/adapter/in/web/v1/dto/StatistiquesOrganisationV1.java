package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * Organisation dashboard statistics.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record StatistiquesOrganisationV1(
        long utilisateursActifs,
        long objetsSurveilles,
        long mesuresAujourdhui,
        long alertesAujourdhui,
        long appareilsActifs,
        long appareilsInactifs,
        List<TendanceJournaliereV1> tendanceMesures7j,
        List<TendanceJournaliereV1> tendanceAlertes7j
) {
}
