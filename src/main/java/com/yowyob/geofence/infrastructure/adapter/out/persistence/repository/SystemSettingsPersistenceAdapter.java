package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.SystemSettings;
import com.yowyob.geofence.domain.port.out.SystemSettingsPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.SystemSettingsPersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.Optional;

/**
 * Persistence adapter for the singleton system settings row.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class SystemSettingsPersistenceAdapter implements SystemSettingsPersistencePort {

    private final SystemSettingsJpaRepository system_settings_jpa_repository;
    private final SystemSettingsPersistenceMapper system_settings_persistence_mapper;

    public SystemSettingsPersistenceAdapter(
            SystemSettingsJpaRepository system_settings_jpa_repository,
            SystemSettingsPersistenceMapper system_settings_persistence_mapper
    ) {
        this.system_settings_jpa_repository = system_settings_jpa_repository;
        this.system_settings_persistence_mapper = system_settings_persistence_mapper;
    }

    @Override
    public Optional<SystemSettings> findSingleton() {
        return system_settings_jpa_repository.findById(SystemSettings.SINGLETON_ID)
                .map(system_settings_persistence_mapper::toDomain);
    }

    @Override
    public SystemSettings save(SystemSettings settings) {
        return system_settings_persistence_mapper.toDomain(
                system_settings_jpa_repository.save(system_settings_persistence_mapper.toEntity(settings))
        );
    }
}
