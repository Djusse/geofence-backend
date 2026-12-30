package com.yowyob.geofence.domain.model.devicemanager;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/** A type of sensor: what it measures and where each value is in the manufacturer's data. */
public record DeviceModel(
        UUID id,
        UUID connectorId,
        String name,
        String manufacturer,
        List<ModelMeasure> measures,
        String batteryPath,
        Instant createdAt,
        Instant updatedAt
) {
}
