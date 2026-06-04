package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Platform;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Use case port for retrieving platform information.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface GetPlatformUseCase {
    Optional<Platform> getPlatform(UUID id);
    List<Platform> getPlatformsByDeveloper(UUID developer_id);
    List<Platform> getAllPlatforms();
}
