package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.AlertNotFoundException;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertStatus;
import com.yowyob.geofence.domain.model.AlertSummary;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.out.AlertPersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Consumption agent: filtered alert listing, read/unread lifecycle and counters.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class AlertQueryService implements ManageAlertsUseCase {

    private static final int MAX_BULK_READ = 1000;

    private final AlertPersistencePort alerts;

    public AlertQueryService(AlertPersistencePort alerts) {
        this.alerts = alerts;
    }

    @Override
    public List<Alert> list(AlertFilter filter, int page, int size) {
        return alerts.findByFilter(filter == null ? AlertFilter.empty() : filter, page, size);
    }

    @Override
    public Optional<Alert> get(UUID alertId) {
        return alerts.findById(alertId);
    }

    @Override
    @Transactional
    public Alert markRead(UUID alertId) {
        Alert alert = require(alertId);
        alert.markRead();
        return alerts.save(alert);
    }

    @Override
    @Transactional
    public Alert markUnread(UUID alertId) {
        Alert alert = require(alertId);
        alert.markUnread();
        return alerts.save(alert);
    }

    @Override
    @Transactional
    public long markAllRead(AlertFilter filter) {
        AlertFilter base = filter == null ? AlertFilter.empty() : filter;
        AlertFilter unreadOnly = new AlertFilter(
                base.platformId(), base.ownerUserId(), base.ownerType(), base.objectId(),
                base.parameterId(), AlertStatus.UNREAD, base.ruleType(), base.severity(),
                base.channel(), base.from(), base.to()
        );
        List<Alert> unread = alerts.findByFilter(unreadOnly, 0, MAX_BULK_READ);
        for (Alert alert : unread) {
            alert.markRead();
            alerts.save(alert);
        }
        return unread.size();
    }

    @Override
    public AlertSummary summary(AlertFilter filter) {
        AlertFilter base = filter == null ? AlertFilter.empty() : filter;
        long total = alerts.countByFilter(base);
        long unread = alerts.countByFilterAndStatus(base, AlertStatus.UNREAD);
        return new AlertSummary(total, unread, total - unread);
    }

    @Override
    @Transactional
    public void delete(UUID alertId) {
        require(alertId);
        alerts.deleteById(alertId);
    }

    private Alert require(UUID alertId) {
        return alerts.findById(alertId)
                .orElseThrow(() -> new AlertNotFoundException("Alert not found: " + alertId));
    }
}
