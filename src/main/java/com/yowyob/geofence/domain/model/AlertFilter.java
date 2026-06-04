package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Filter criteria for querying alerts. All fields are optional (null = no constraint).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record AlertFilter(
        UUID platformId,
        UUID ownerUserId,
        UserRole ownerType,
        UUID objectId,
        UUID parameterId,
        AlertStatus status,
        RuleType ruleType,
        Severity severity,
        NotificationChannel channel,
        Instant from,
        Instant to
) {
    public static AlertFilter empty() {
        return new AlertFilter(null, null, null, null, null, null, null, null, null, null, null);
    }
}
