package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.SystemAlert;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SystemAlertEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link SystemAlert} and its JPA entity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class SystemAlertPersistenceMapper {

    public SystemAlert toDomain(SystemAlertEntity entity) {
        return new SystemAlert(
                entity.getId(),
                entity.getAlertType(),
                entity.getMessage(),
                entity.getCible(),
                entity.getStatut(),
                entity.getCurrentValue(),
                entity.getThresholdValue(),
                entity.getCreatedAt(),
                entity.getUpdatedAt(),
                entity.getResolvedAt(),
                entity.getLastNotifiedAt()
        );
    }

    public SystemAlertEntity toEntity(SystemAlert domain) {
        return new SystemAlertEntity(
                domain.id(),
                domain.alertType(),
                domain.message(),
                domain.cible(),
                domain.statut(),
                domain.currentValue(),
                domain.thresholdValue(),
                domain.createdAt(),
                domain.updatedAt(),
                domain.resolvedAt(),
                domain.lastNotifiedAt()
        );
    }
}
