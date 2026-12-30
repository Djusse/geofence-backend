package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.PlatformObject;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for platform object persistence operations.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface PlatformObjectPersistencePort {
    PlatformObject save(PlatformObject object);
    Optional<PlatformObject> findById(UUID id);
    Optional<PlatformObject> findByPlatformIdAndExternalIdentifier(UUID platform_id, UUID external_identifier);

    /**
     * Looks up an object by the partner-side end-user identifier (P5). Several objects may legally
     * share the same identifier, so the first match is returned — callers only use it to detect
     * an existing registration.
     */
    Optional<PlatformObject> findFirstByPlatformIdAndExternalUserId(UUID platform_id, String external_user_id);

    List<PlatformObject> findAllByPlatformId(UUID platform_id);
    long countByPlatformId(UUID platform_id);
    long countByPlatformIdAndActive(UUID platform_id, boolean active);
    void deleteById(UUID id);
}
