package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.Platform;

import java.time.Instant;
import java.util.UUID;

/**
 * DTO representing a platform response.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record PlatformResponse(
        @JsonProperty("id") UUID id,
        @JsonProperty("developer_id") UUID developerId,
        @JsonProperty("name") String name,
        @JsonProperty("description") String description,
        @JsonProperty("active") boolean active,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        @JsonProperty("webhook") WebhookResponse webhook
) {
    public static PlatformResponse fromDomain(Platform domain) {
        if (domain == null) {
            return null;
        }
        return new PlatformResponse(
                domain.id(),
                domain.developer_id(),
                domain.name(),
                domain.description(),
                domain.isActive(),
                domain.created_at(),
                domain.updated_at(),
                WebhookResponse.fromDomain(domain.webhook())
        );
    }
}
