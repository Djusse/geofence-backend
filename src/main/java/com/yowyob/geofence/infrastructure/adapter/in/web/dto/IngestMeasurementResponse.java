package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.yowyob.geofence.domain.model.IngestionResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * API representation of an ingestion outcome.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record IngestMeasurementResponse(
        UUID objectId,
        List<String> accepted,
        List<IgnoredItem> ignored,
        int alertsRaised,
        Instant recordedAt
) {
    public record IgnoredItem(String name, String reason) {}

    public static IngestMeasurementResponse fromDomain(IngestionResult r) {
        return new IngestMeasurementResponse(
                r.objectId(),
                r.accepted(),
                r.ignored().stream().map(i -> new IgnoredItem(i.name(), i.reason())).toList(),
                r.alertsRaised(),
                r.recordedAt()
        );
    }
}
