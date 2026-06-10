package com.yowyob.geofence.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

/**
 * Periodically evaluates SuperAdmin system alert thresholds.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class V1SystemAlertMonitorScheduler {

    private static final Logger LOG = LoggerFactory.getLogger(V1SystemAlertMonitorScheduler.class);

    private final V1SystemAlertService v1_system_alert_service;

    public V1SystemAlertMonitorScheduler(V1SystemAlertService v1_system_alert_service) {
        this.v1_system_alert_service = v1_system_alert_service;
    }

    @Scheduled(fixedRateString = "${geofence.system-alerts.poll-interval-ms:60000}")
    public void pollThresholds() {
        try {
            v1_system_alert_service.evaluateThresholds();
        } catch (Exception exception) {
            LOG.warn("System alert threshold evaluation failed: {}", exception.getMessage());
        }
    }
}
