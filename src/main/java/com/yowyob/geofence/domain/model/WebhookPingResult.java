package com.yowyob.geofence.domain.model;

/**
 * Result of testing/pinging a webhook endpoint.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record WebhookPingResult(
        String status,
        int http_status,
        String message
) {}
