package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Device attached to a monitored object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record AppareilV1(
        UUID id,
        UUID objetId,
        String nom,
        String typeAppareil,
        /** Interval between two batches in seconds (L6), always present. */
        int transmissionIntervalSeconds,
        String cleApi,
        String statut,
        /** Date of the latest measurement of the object, null while nothing was received. */
        Instant derniereMesureAt,
        Instant createdAt,
        Instant updatedAt
) {
}
