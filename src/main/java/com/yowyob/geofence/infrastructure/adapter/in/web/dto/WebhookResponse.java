package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.Webhook;

import java.time.Instant;

/**
 * DTO representing a webhook configuration response.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record WebhookResponse(
        @JsonProperty("url") String url,
        @JsonProperty("secret") String secret,
        @JsonProperty("active") boolean active,
        @JsonProperty("created_at") Instant createdAt
) {
    public static WebhookResponse fromDomain(Webhook domain) {
        if (domain == null) {
            return null;
        }
        return new WebhookResponse(
                domain.url(),
                domain.secret(),
                domain.isActive(),
                domain.created_at()
        );
    }
}
