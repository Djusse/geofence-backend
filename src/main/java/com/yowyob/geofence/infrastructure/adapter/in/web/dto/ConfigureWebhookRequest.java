package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for configuring or registering a platform webhook.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record ConfigureWebhookRequest(
        @NotBlank(message = "Webhook URL cannot be blank")
        @JsonProperty("url")
        String url,

        @JsonProperty("secret")
        String secret
) {}
