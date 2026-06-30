package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertSummary;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Input port for consuming alerts: filtered listing, read/unread lifecycle and counters.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface ManageAlertsUseCase {

    List<Alert> list(AlertFilter filter, int page, int size);

    Optional<Alert> get(UUID alertId);

    Alert markRead(UUID alertId);

    Alert markUnread(UUID alertId);

    long markAllRead(AlertFilter filter);

    AlertSummary summary(AlertFilter filter);

    void delete(UUID alertId);
}
