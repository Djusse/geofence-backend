package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.yowyob.geofence.domain.model.Alert;

import java.time.Instant;
import java.util.UUID;

/**
 * API representation of an {@link Alert}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record AlertResponse(
        UUID id,
        UUID objectId,
        UUID externalIdentifier,
        UUID parameterId,
        String parameterName,
        String parameterType,
        UUID platformId,
        UUID ownerUserId,
        String ownerType,
        String ruleType,
        String severity,
        String triggeringValue,
        String message,
        String status,
        String notificationChannel,
        String notificationStatus,
        int deliveryAttempts,
        Instant createdAt,
        Instant readAt,
        Instant notifiedAt
) {
    public static AlertResponse fromDomain(Alert a) {
        return new AlertResponse(
                a.id(), a.objectId(), a.externalIdentifier(), a.parameterId(), a.parameterName(),
                a.parameterType() == null ? null : a.parameterType().name(),
                a.platformId(), a.ownerUserId(),
                a.ownerType() == null ? null : a.ownerType().name(),
                a.ruleType().name(), a.severity().name(), a.triggeringValue(), a.message(),
                a.status().name(), a.notificationChannel().name(), a.notificationStatus().name(),
                a.deliveryAttempts(), a.createdAt(), a.readAt(), a.notifiedAt()
        );
    }
}
