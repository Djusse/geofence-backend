package com.yowyob.geofence.domain.model;

/**
 * Summary statistics of platforms for a developer dashboard.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record PlatformSummary(
        long total_platforms,
        long active_platforms,
        long inactive_platforms,
        int max_platforms_allowed,
        long remaining_slots
) {}
