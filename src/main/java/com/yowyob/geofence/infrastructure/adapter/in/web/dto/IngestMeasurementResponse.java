package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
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
        @JsonProperty("object_id")
        UUID objectId,

        @JsonProperty("accepted")
        List<String> accepted,

        @JsonProperty("stored")
        List<String> stored,

        @JsonProperty("aggregated")
        List<String> aggregated,

        @JsonProperty("skipped_storage")
        List<SkippedStorageItem> skippedStorage,

        @JsonProperty("ignored")
        List<IgnoredItem> ignored,

        @JsonProperty("alerts_raised")
        int alertsRaised,

        @JsonProperty("recorded_at")
        Instant recordedAt
) {
    public record IgnoredItem(
            @JsonProperty("name") String name,
            @JsonProperty("reason") String reason
    ) {}

    public record SkippedStorageItem(
            @JsonProperty("name") String name,
            @JsonProperty("reason") String reason
    ) {}

    public static IngestMeasurementResponse fromDomain(IngestionResult r) {
        return new IngestMeasurementResponse(
                r.objectId(),
                r.accepted(),
                r.stored(),
                r.aggregated(),
                r.skippedStorage().stream()
                        .map(s -> new SkippedStorageItem(s.name(), s.reason()))
                        .toList(),
                r.ignored().stream().map(i -> new IgnoredItem(i.name(), i.reason())).toList(),
                r.alertsRaised(),
                r.recordedAt()
        );
    }
}
