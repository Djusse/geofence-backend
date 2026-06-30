package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.PlatformObjectSummary;

/**
 * Response payload for platform object statistics.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record PlatformObjectSummaryResponse(
        @JsonProperty("total_objects")
        long totalObjects,

        @JsonProperty("active_objects")
        long activeObjects,

        @JsonProperty("inactive_objects")
        long inactiveObjects,

        @JsonProperty("max_objects_allowed")
        int maxObjectsAllowed,

        @JsonProperty("remaining_slots")
        long remainingSlots
) {
    public static PlatformObjectSummaryResponse fromDomain(PlatformObjectSummary summary) {
        return new PlatformObjectSummaryResponse(
                summary.total_objects(),
                summary.active_objects(),
                summary.inactive_objects(),
                summary.max_objects_allowed(),
                summary.remaining_slots()
        );
    }
}
