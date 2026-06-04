package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.yowyob.geofence.domain.model.AlertSummary;

/**
 * API representation of alert counters.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record AlertSummaryResponse(long total, long unread, long read) {
    public static AlertSummaryResponse fromDomain(AlertSummary s) {
        return new AlertSummaryResponse(s.total(), s.unread(), s.read());
    }
}
