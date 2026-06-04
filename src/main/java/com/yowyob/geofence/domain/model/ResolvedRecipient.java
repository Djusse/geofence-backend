package com.yowyob.geofence.domain.model;

import java.util.UUID;

/**
 * The resolved destination for an alert notification: who owns the alert and through
 * which channel they should be reached.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record ResolvedRecipient(
        UUID platformId,
        UUID ownerUserId,
        UserRole ownerType,
        NotificationChannel channel,
        Webhook webhook,
        String email
) {
    public static ResolvedRecipient none(UUID platformId) {
        return new ResolvedRecipient(platformId, null, null, NotificationChannel.NONE, null, null);
    }
}
