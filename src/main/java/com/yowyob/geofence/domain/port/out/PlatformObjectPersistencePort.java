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
    List<PlatformObject> findAllByPlatformId(UUID platform_id);
    long countByPlatformId(UUID platform_id);
    long countByPlatformIdAndActive(UUID platform_id, boolean active);
    void deleteById(UUID id);
}
