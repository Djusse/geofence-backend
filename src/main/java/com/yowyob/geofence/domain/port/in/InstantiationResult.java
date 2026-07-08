package com.yowyob.geofence.domain.port.in;

import java.util.Map;
import java.util.UUID;

public record InstantiationResult(
        UUID objectId,
        String deviceApiKey,
        String ingestionUrl,
        Map<String, Object> configurationMobile
) {
}
