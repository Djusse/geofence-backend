package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PlatformObjectSummary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Input port for platform object lifecycle management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface ManagePlatformObjectUseCase {
    default PlatformObject registerObject(UUID platform_id, String name, UUID external_identifier) {
        return registerObject(platform_id, name, external_identifier, null, null, null);
    }

    default PlatformObject registerObject(
            UUID platform_id,
            String name,
            UUID external_identifier,
            String description,
            String object_type
    ) {
        return registerObject(platform_id, name, external_identifier, description, object_type, null);
    }

    PlatformObject registerObject(
            UUID platform_id,
            String name,
            UUID external_identifier,
            String description,
            String object_type,
            String external_user_id
    );

    default PlatformObject updateObject(UUID platform_id, UUID object_id, String name) {
        return updateObject(platform_id, object_id, name, null, null);
    }

    PlatformObject updateObject(
            UUID platform_id,
            UUID object_id,
            String name,
            String description,
            String object_type
    );
    PlatformObject activateObject(UUID platform_id, UUID object_id);
    PlatformObject deactivateObject(UUID platform_id, UUID object_id);
    void deleteObject(UUID platform_id, UUID object_id);
    Optional<PlatformObject> getObject(UUID platform_id, UUID object_id);
    Optional<PlatformObject> getObjectByExternalIdentifier(UUID platform_id, UUID external_identifier);
    List<PlatformObject> listObjects(UUID platform_id);
    PlatformObjectSummary getObjectSummary(UUID platform_id);
}
