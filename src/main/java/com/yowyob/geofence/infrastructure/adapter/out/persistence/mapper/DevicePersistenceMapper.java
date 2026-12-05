package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.DeviceEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper for device domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class DevicePersistenceMapper {

    public Device toDomain(DeviceEntity entity) {
        if (entity == null) {
            return null;
        }
        return new Device(
                entity.getId(),
                entity.getObjectId(),
                entity.getName(),
                entity.getApiKey(),
                DeviceType.fromValue(entity.getDeviceType()).orElse(DeviceType.MOBILE_APP),
                entity.getTransmissionIntervalSeconds(),
                entity.isActive(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
    }

    public DeviceEntity toEntity(Device domain) {
        if (domain == null) {
            return null;
        }
        return new DeviceEntity(
                domain.id(),
                domain.object_id(),
                domain.name(),
                domain.api_key(),
                domain.type().wireValue(),
                domain.transmission_interval_seconds(),
                domain.isActive(),
                domain.created_at(),
                domain.updated_at()
        );
    }
}
