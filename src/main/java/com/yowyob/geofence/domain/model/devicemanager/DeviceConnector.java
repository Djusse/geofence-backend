package com.yowyob.geofence.domain.model.devicemanager;

import java.time.Instant;
import java.util.UUID;

/** How Yowfencer exchanges with one manufacturer: we query it (PULL) or it calls us (PUSH). */
public record DeviceConnector(
        UUID id,
        String name,
        Mode mode,
        String baseUrl,
        ConnectorSettings settings,
        ConnectorAuth auth,
        int pollIntervalSeconds,
        boolean active,
        String receptionToken,
        Instant lastSyncAt,
        String lastError,
        int consecutiveFailures,
        Instant nextPollAt,
        Instant createdAt,
        Instant updatedAt
) {
    public enum Mode { PULL, PUSH }
}
