package com.yowyob.geofence.domain.model.devicemanager;

/** Sensor with the names needed by the administration list. */
public record ManagedDeviceView(
        ManagedDevice device,
        String modelName,
        String connectorName,
        int pollIntervalSeconds,
        String objectName,
        String platformName
) {
}
