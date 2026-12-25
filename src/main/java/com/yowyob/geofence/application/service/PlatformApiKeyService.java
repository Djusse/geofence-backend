package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.PlatformNotFoundException;
import com.yowyob.geofence.domain.model.PlatformApiKey;
import com.yowyob.geofence.domain.port.in.ManagePlatformApiKeyUseCase;
import com.yowyob.geofence.domain.port.out.PlatformApiKeyPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Application service for platform organization API keys.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class PlatformApiKeyService implements ManagePlatformApiKeyUseCase {

    private final PlatformApiKeyPersistencePort platform_api_key_persistence_port;
    private final PlatformPersistencePort platform_persistence_port;

    public PlatformApiKeyService(
            PlatformApiKeyPersistencePort platform_api_key_persistence_port,
            PlatformPersistencePort platform_persistence_port
    ) {
        this.platform_api_key_persistence_port = platform_api_key_persistence_port;
        this.platform_persistence_port = platform_persistence_port;
    }

    @Override
    public PlatformApiKey create(UUID platform_id, String name, Instant expire_at) {
        requirePlatform(platform_id);
        PlatformApiKey api_key = PlatformApiKey.create(platform_id, name, expire_at);
        return platform_api_key_persistence_port.save(api_key);
    }

    @Override
    public void revoke(UUID platform_id, UUID key_id) {
        PlatformApiKey api_key = platform_api_key_persistence_port.findById(key_id)
                .orElseThrow(() -> new com.yowyob.geofence.domain.exception.PlatformApiKeyNotFoundException("Clé API introuvable: " + key_id));
        if (!api_key.platform_id().equals(platform_id)) {
            throw new com.yowyob.geofence.domain.exception.PlatformApiKeyNotFoundException("Clé API introuvable: " + key_id);
        }
        api_key.revoke();
        platform_api_key_persistence_port.save(api_key);
    }

    @Override
    public List<PlatformApiKey> listByPlatform(UUID platform_id) {
        requirePlatform(platform_id);
        return platform_api_key_persistence_port.findAllByPlatformId(platform_id);
    }

    private void requirePlatform(UUID platform_id) {
        platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + platform_id));
    }
}
