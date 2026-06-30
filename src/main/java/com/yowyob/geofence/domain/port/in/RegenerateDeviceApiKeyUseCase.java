package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Device;

import java.util.UUID;

/**
 * Input port for regenerating a device API key.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface RegenerateDeviceApiKeyUseCase {

    Device regenerateApiKey(UUID platform_id, UUID object_id, UUID device_id);
}
