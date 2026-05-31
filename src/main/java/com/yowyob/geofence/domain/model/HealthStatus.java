package com.yowyob.geofence.domain.model;

/**
 * Domain value object representing application health state.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
public record HealthStatus(HealthState state) {

    /**
     * Creates a health status from the given state.
     *
     * @param state health state
     * @return corresponding {@link HealthStatus}
     */
    public static HealthStatus of(HealthState state) {
        return new HealthStatus(state);
    }
}
