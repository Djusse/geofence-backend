package com.yowyob.geofence.domain.model.devicemanager;

import java.time.Instant;
import java.util.Map;

/** Values read for one sensor at one instant, indexed by measure key. */
public record SensorReading(Instant timestamp, Map<String, Object> values, Integer battery) {
}
