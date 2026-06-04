package com.yowyob.geofence.domain.model;

/**
 * Aggregate counters for a set of alerts (e.g. for an unread badge).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record AlertSummary(long total, long unread, long read) {
}
