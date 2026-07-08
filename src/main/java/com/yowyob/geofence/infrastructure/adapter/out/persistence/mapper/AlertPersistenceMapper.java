package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link Alert} and its JPA entity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class AlertPersistenceMapper {

    public AlertEntity toEntity(Alert a) {
        AlertEntity e = new AlertEntity();
        e.setId(a.id());
        e.setObjectId(a.objectId());
        e.setExternalIdentifier(a.externalIdentifier());
        e.setParameterId(a.parameterId());
        e.setParameterName(a.parameterName());
        e.setParameterType(a.parameterType());
        e.setPlatformId(a.platformId());
        e.setOwnerUserId(a.ownerUserId());
        e.setOwnerType(a.ownerType());
        e.setRuleType(a.ruleType());
        e.setSeverity(a.severity());
        e.setTriggeringValue(a.triggeringValue());
        e.setMessage(a.message());
        e.setStatus(a.status());
        e.setNotificationChannel(a.notificationChannel());
        e.setNotificationStatus(a.notificationStatus());
        e.setDeliveryAttempts(a.deliveryAttempts());
        e.setCreatedAt(a.createdAt());
        e.setReadAt(a.readAt());
        e.setNotifiedAt(a.notifiedAt());
        e.setExternalUserId(a.externalUserId());
        return e;
    }

    public Alert toDomain(AlertEntity e) {
        return new Alert(
                e.getId(), e.getObjectId(), e.getExternalIdentifier(), e.getParameterId(),
                e.getParameterName(), e.getParameterType(), e.getPlatformId(), e.getOwnerUserId(),
                e.getOwnerType(), e.getRuleType(), e.getSeverity(), e.getTriggeringValue(),
                e.getMessage(), e.getStatus(), e.getNotificationChannel(), e.getNotificationStatus(),
                e.getDeliveryAttempts(), e.getCreatedAt(), e.getReadAt(), e.getNotifiedAt(),
                e.getExternalUserId()
        );
    }
}
