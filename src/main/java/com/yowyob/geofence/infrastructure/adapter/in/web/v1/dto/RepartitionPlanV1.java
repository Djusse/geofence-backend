package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * Active subscription count grouped by plan name.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record RepartitionPlanV1(
        String plan,
        long count
) {
}
