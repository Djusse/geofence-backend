package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;
import java.util.UUID;

/**
 * Latest known position for a monitored object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PositionObjetV1(
        UUID parametreId,
        UUID objetId,
        MesureGeospatialeV1 mesure,
        Instant timestamp
) {
}
