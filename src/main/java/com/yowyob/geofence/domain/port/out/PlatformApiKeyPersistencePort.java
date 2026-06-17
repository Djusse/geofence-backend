package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.PlatformApiKey;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for platform API key persistence.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface PlatformApiKeyPersistencePort {
    PlatformApiKey save(PlatformApiKey api_key);
    Optional<PlatformApiKey> findById(UUID id);
    List<PlatformApiKey> findAllByPlatformId(UUID platform_id);
    Optional<PlatformApiKey> findByApiKey(String api_key);
}
