package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.PlatformSummary;

/**
 * DTO representing platform statistics for developer dashboard.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record PlatformSummaryResponse(
        @JsonProperty("total_platforms") long totalPlatforms,
        @JsonProperty("active_platforms") long activePlatforms,
        @JsonProperty("inactive_platforms") long inactivePlatforms,
        @JsonProperty("max_platforms_allowed") int maxPlatformsAllowed,
        @JsonProperty("remaining_slots") long remainingSlots
) {
    public static PlatformSummaryResponse fromDomain(PlatformSummary domain) {
        if (domain == null) {
            return null;
        }
        return new PlatformSummaryResponse(
                domain.total_platforms(),
                domain.active_platforms(),
                domain.inactive_platforms(),
                domain.max_platforms_allowed(),
                domain.remaining_slots()
        );
    }
}
