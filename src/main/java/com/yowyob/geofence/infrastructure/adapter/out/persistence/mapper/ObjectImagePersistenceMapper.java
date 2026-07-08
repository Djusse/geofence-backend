package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.ObjectImage;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ObjectImageEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link ObjectImage} and its JPA entity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class ObjectImagePersistenceMapper {

    public ObjectImageEntity toEntity(ObjectImage d) {
        return new ObjectImageEntity(
                d.id(), d.objectId(), d.fileName(), d.storagePath(), d.url(),
                d.contentType(), d.sizeBytes(), d.position(), d.createdAt()
        );
    }

    public ObjectImage toDomain(ObjectImageEntity e) {
        return new ObjectImage(
                e.getId(), e.getObjectId(), e.getFileName(), e.getStoragePath(), e.getUrl(),
                e.getContentType(), e.getSizeBytes(), e.getPosition(), e.getCreatedAt()
        );
    }
}
