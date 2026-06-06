package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.PlatformApiKey;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Platform-level API key management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface ManagePlatformApiKeyUseCase {

    PlatformApiKey create(UUID platform_id, String name, Instant expire_at);

    void revoke(UUID platform_id, UUID key_id);

    List<PlatformApiKey> listByPlatform(UUID platform_id);
}
