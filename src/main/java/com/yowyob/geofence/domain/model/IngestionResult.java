package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Outcome of ingesting a device measurement batch.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record IngestionResult(
        UUID objectId,
        List<String> accepted,
        List<String> stored,
        List<String> aggregated,
        List<SkippedStorage> skippedStorage,
        List<Ignored> ignored,
        int alertsRaised,
        Instant recordedAt
) {
    public record Ignored(String name, String reason) {}

    public record SkippedStorage(String name, String reason) {}
}
