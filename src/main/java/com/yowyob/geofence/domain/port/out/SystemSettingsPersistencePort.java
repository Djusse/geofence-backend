package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.SystemSettings;

import java.util.Optional;

/**
 * Output port for the singleton system settings row.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface SystemSettingsPersistencePort {

    Optional<SystemSettings> findSingleton();

    SystemSettings save(SystemSettings settings);
}
