package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.PlatformObject;

import java.time.Instant;
import java.util.UUID;

/**
 * Response payload for a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record PlatformObjectResponse(
        @JsonProperty("id")
        UUID id,

        @JsonProperty("platform_id")
        UUID platformId,

        @JsonProperty("name")
        String name,

        @JsonProperty("external_identifier")
        UUID externalIdentifier,

        @JsonProperty("active")
        boolean active,

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("updated_at")
        Instant updatedAt
) {
    public static PlatformObjectResponse fromDomain(PlatformObject object) {
        return new PlatformObjectResponse(
                object.id(),
                object.platform_id(),
                object.name(),
                object.external_identifier(),
                object.isActive(),
                object.created_at(),
                object.updated_at()
        );
    }
}
