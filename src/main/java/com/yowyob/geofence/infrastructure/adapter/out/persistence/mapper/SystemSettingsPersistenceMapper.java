package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.SystemSettings;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SystemSettingsEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper between {@link SystemSettings} and its JPA entity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class SystemSettingsPersistenceMapper {

    public SystemSettings toDomain(SystemSettingsEntity entity) {
        return new SystemSettings(
                entity.getId(),
                entity.getSeuilAlertesParJourGlobal(),
                entity.getSeuilMesuresParMinuteGlobal(),
                entity.isModeMaintenance(),
                entity.getMessageMaintenanceFr(),
                entity.getMessageMaintenanceEn(),
                entity.getEmailAlerteSysteme(),
                entity.getEmailRapportJournalier(),
                entity.isEnvoyerRapportJournalier(),
                entity.getRetentionDonneesDefautJours(),
                entity.getRetentionLogsJours(),
                entity.getUpdatedAt()
        );
    }

    public SystemSettingsEntity toEntity(SystemSettings domain) {
        return new SystemSettingsEntity(
                domain.id(),
                domain.seuilAlertesParJourGlobal(),
                domain.seuilMesuresParMinuteGlobal(),
                domain.modeMaintenance(),
                domain.messageMaintenanceFr(),
                domain.messageMaintenanceEn(),
                domain.emailAlerteSysteme(),
                domain.emailRapportJournalier(),
                domain.envoyerRapportJournalier(),
                domain.retentionDonneesDefautJours(),
                domain.retentionLogsJours(),
                domain.updatedAt()
        );
    }
}
