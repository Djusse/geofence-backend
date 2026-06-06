package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.time.Instant;

/**
 * Date range for export and report queries.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PlageDateV1(
        Instant debut,
        Instant fin
) {
}
