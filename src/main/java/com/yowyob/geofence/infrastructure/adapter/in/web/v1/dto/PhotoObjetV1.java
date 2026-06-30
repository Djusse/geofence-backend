package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.yowyob.geofence.domain.model.ObjectImage;

import java.time.Instant;
import java.util.UUID;

/**
 * Object photo payload aligned with the frontend {@code ObjectPhoto} type.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PhotoObjetV1(
        UUID id,
        UUID objectId,
        String url,
        String filename,
        String alt,
        Instant uploadedAt,
        int order
) {
    public static PhotoObjetV1 fromDomain(ObjectImage image) {
        return new PhotoObjetV1(
                image.id(),
                image.objectId(),
                image.url(),
                image.fileName(),
                null,
                image.createdAt(),
                image.position()
        );
    }
}
