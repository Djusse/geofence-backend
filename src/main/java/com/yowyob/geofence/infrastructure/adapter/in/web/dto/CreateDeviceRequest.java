package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * Request payload for registering a device.
 *
 * <p>{@code typeAppareil} is optional: {@code mobile_app} (default) for the
 * Yowfencer mobile application paired with a QR code, {@code hardware_sensor} for
 * a dedicated probe provisioned physically. Any other value is rejected with 400.</p>
 *
 * <p>{@code transmissionIntervalSeconds} is mandatory (L6): the interval is
 * carried by the QR payload, so the mobile app never falls back on an
 * unmanaged local frequency. Accepted range is 5 s .. 86 400 s (24 h).</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record CreateDeviceRequest(
        @NotBlank(message = "Device name cannot be blank")
        @JsonProperty("name")
        String name,

        @JsonProperty("typeAppareil")
        String typeAppareil,

        @NotNull(message = "transmissionIntervalSeconds is mandatory")
        @Min(value = 5, message = "transmissionIntervalSeconds must be at least 5 seconds")
        @Max(value = 86400, message = "transmissionIntervalSeconds must be at most 86400 seconds")
        @JsonProperty("transmissionIntervalSeconds")
        Integer transmissionIntervalSeconds
) {}
