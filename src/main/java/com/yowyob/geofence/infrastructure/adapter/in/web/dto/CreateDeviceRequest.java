package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;

/**
 * Request payload for registering a device.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record CreateDeviceRequest(
        @NotBlank(message = "Device name cannot be blank")
        @JsonProperty("name")
        String name
) {}
