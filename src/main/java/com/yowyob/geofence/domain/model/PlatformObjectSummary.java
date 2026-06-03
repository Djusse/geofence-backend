package com.yowyob.geofence.domain.model;

/**
 * Summary statistics of objects for a platform dashboard.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record PlatformObjectSummary(
        long total_objects,
        long active_objects,
        long inactive_objects,
        int max_objects_allowed,
        long remaining_slots
) {}
