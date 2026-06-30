package com.yowyob.geofence.domain.model;

import java.util.Arrays;
import java.util.Comparator;

/**
 * All possible health states for the application and its components.
 *
 * @author Yowyob Geofence Team
 * @since 2026-05-31
 */
public enum HealthState {

    UP(0),
    DEGRADED(1),
    UNKNOWN(2),
    OUT_OF_SERVICE(3),
    DOWN(4);

    private static final Comparator<HealthState> SEVERITY_ORDER = Comparator.comparingInt(HealthState::severity);

    private final int severity;

    HealthState(int severity) {
        this.severity = severity;
    }

    /**
     * Returns whether the API should respond with a successful HTTP status.
     *
     * @return {@code true} when the state is {@link #UP} or {@link #DEGRADED}
     */
    public boolean isSuccessfulResponse() {
        return this == UP || this == DEGRADED;
    }

    /**
     * Aggregates multiple component states into a single overall state.
     * The most severe state wins.
     *
     * @param component_states states reported by health indicators
     * @return aggregated {@link HealthState}
     */
    public static HealthState aggregate(HealthState... component_states) {
        if (component_states.length == 0) {
            return UNKNOWN;
        }

        return Arrays.stream(component_states)
                .max(SEVERITY_ORDER)
                .orElse(UNKNOWN);
    }

    private int severity() {
        return severity;
    }
}
