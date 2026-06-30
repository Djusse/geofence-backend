package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * Daily volume trend point.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record TendanceJournaliereV1(
        String date,
        long volume
) {
}
