package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.SystemAlert;

import java.util.List;
import java.util.Optional;

/**
 * Output port for persisted SuperAdmin system alerts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface SystemAlertPersistencePort {

    SystemAlert save(SystemAlert alert);

    Optional<SystemAlert> findOpenByType(String alert_type);

    List<SystemAlert> findRecent(int limit);
}
