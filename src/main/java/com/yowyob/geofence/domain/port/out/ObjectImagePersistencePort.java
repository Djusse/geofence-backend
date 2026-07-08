package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ObjectImage;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for object image metadata persistence.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface ObjectImagePersistencePort {

    ObjectImage save(ObjectImage image);

    Optional<ObjectImage> findById(UUID id);

    List<ObjectImage> findAllByObjectId(UUID objectId);

    long countByObjectId(UUID objectId);

    /** Highest position already used for an object, or -1 if none. */
    int maxPositionByObjectId(UUID objectId);

    void deleteById(UUID id);

    void deleteAllByObjectId(UUID objectId);
}
