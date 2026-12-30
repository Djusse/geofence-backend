package com.yowyob.geofence.domain.model.devicemanager;

/**
 * Shape of a manufacturer's responses. Paths accept {@code {id}}, {@code {depuis}} and
 * {@code {depuis_ms}}; JSON paths follow {@code JsonPathReader}.
 *
 * @param devicesPath        endpoint listing the sensors of the account (optional)
 * @param devicesRecordsPath where the list is in that response
 * @param devicesIdPath      sensor identifier in a list item
 * @param devicesNamePath    sensor name in a list item (optional)
 * @param dataPath           endpoint returning measurements
 * @param recordsPath        where the measurement(s) are in the response
 * @param recordDeviceIdPath sensor identifier in a measurement, needed when a single response
 *                           or push covers several sensors
 * @param timestampPath      measurement date (optional: reception time otherwise)
 * @param timezone           zone applied to dates that carry none
 */
public record ConnectorSettings(
        String devicesPath,
        String devicesRecordsPath,
        String devicesIdPath,
        String devicesNamePath,
        String dataPath,
        String recordsPath,
        String recordDeviceIdPath,
        String timestampPath,
        String timezone
) {
    /** True when one call returns the measurements of every sensor of the account. */
    public boolean sharedDataCall() {
        return dataPath == null || !dataPath.contains("{id}");
    }
}
