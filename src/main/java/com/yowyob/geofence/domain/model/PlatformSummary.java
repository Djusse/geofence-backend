package com.yowyob.geofence.domain.model;

/**
 * Summary statistics of platforms for a developer.
 * One developer = one platform by design — remaining_slots is always 0 or 1.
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
) {
    /** Convenience factory: a developer can have exactly one platform. */
    public static PlatformSummary forDeveloper(long total, long active, long inactive) {
        return new PlatformSummary(total, active, inactive, 1, Math.max(0, 1 - total));
    }
}
