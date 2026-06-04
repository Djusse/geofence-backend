package com.yowyob.geofence.domain.model;

/**
 * Current evaluation state of a (parameter, rule type) pair, used to debounce alerts
 * so that a single alert is raised on the OK -&gt; VIOLATED transition rather than on
 * every incoming measurement.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public enum AlertEvaluationState {
    OK,
    VIOLATED
}
