package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Platform;

import java.util.UUID;

/**
 * Use case port for updating and managing platform lifecycle.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface UpdatePlatformUseCase {
    Platform updatePlatform(UUID id, String description);
    Platform deactivatePlatform(UUID id);
    Platform activatePlatform(UUID id);
}
