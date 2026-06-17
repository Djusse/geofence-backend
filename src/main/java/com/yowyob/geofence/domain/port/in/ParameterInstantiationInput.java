package com.yowyob.geofence.domain.port.in;

import java.util.Map;
import java.util.UUID;

public record ParameterInstantiationInput(
        UUID templateParameterId,
        String parameterName,
        String parameterType, // "NUMERIC", "GEOSPATIAL", "STRING"
        Map<String, Object> rulesConfig
) {
}
