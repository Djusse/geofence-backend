package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.Device;

import java.time.Instant;
import java.util.UUID;

/**
 * Response payload for a device.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public record DeviceResponse(
        @JsonProperty("id")
        UUID id,

        @JsonProperty("object_id")
        UUID objectId,

        @JsonProperty("name")
        String name,

        @JsonProperty("typeAppareil")
        String typeAppareil,

        @JsonProperty("transmissionIntervalSeconds")
        int transmissionIntervalSeconds,

        @JsonProperty("supportsQrCode")
        boolean supportsQrCode,

        @JsonProperty("active")
        boolean active,

        @JsonProperty("created_at")
        Instant createdAt,

        @JsonProperty("updated_at")
        Instant updatedAt
) {
    public static DeviceResponse fromDomain(Device device) {
        return new DeviceResponse(
                device.id(),
                device.object_id(),
                device.name(),
                device.type().wireValue(),
                device.transmission_interval_seconds(),
                device.supportsQrCode(),
                device.isActive(),
                device.created_at(),
                device.updated_at()
        );
    }
}
