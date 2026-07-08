package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Platform;

import java.util.UUID;

/**
 * Use case port for creating a platform.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface CreatePlatformUseCase {
    Platform createPlatform(UUID developer_id, String name, String description);
}
