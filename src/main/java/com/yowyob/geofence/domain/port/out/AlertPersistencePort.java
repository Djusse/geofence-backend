package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertStatus;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for alert persistence and filtered queries.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface AlertPersistencePort {

    Alert save(Alert alert);

    Optional<Alert> findById(UUID id);

    List<Alert> findByFilter(AlertFilter filter, int page, int size);

    long countByFilter(AlertFilter filter);

    long countByFilterAndStatus(AlertFilter filter, AlertStatus status);

    void deleteById(UUID id);

    /** Delete all alerts for a given parameter (used on parameter deletion). */
    void deleteAllByParameterId(UUID parameterId);
}
