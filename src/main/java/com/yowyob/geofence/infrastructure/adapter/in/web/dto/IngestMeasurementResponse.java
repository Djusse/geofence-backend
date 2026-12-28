package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.IngestionResult;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * API representation of an ingestion outcome. Every accepted reading is stored, so
 * {@code stored} repeats {@code accepted}; {@code aggregated} and {@code skipped_storage}
 * are always empty and only kept for existing clients.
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
                r.accepted(),
                List.of(),
                List.of(),
                r.ignored().stream().map(i -> new IgnoredItem(i.name(), i.reason())).toList(),
                r.alertsRaised(),
                r.recordedAt()
        );
    }
}
