package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ObjectTemplate;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for object template persistence.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface ObjectTemplatePersistencePort {
    ObjectTemplate save(ObjectTemplate template);
    Optional<ObjectTemplate> findById(UUID id);
    List<ObjectTemplate> findAllByPlatformId(UUID platform_id);
    void deleteById(UUID id);
}
