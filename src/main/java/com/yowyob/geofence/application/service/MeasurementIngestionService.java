package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.IngestionTransactionService.IngestOutcome;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.IngestionResult;
import com.yowyob.geofence.domain.model.KernelLocationObservation;
import com.yowyob.geofence.domain.model.KernelNetworkObservation;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import com.yowyob.geofence.domain.port.out.KernelTelemetryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Ingestion agent (orchestration): runs the transactional ingest+evaluation, then
 * dispatches notifications for the alerts that were raised. Dispatch happens after the
 * transaction commits so external calls never hold a database transaction open.
 *
 * <p>Now also relays telemetry observations to the Kernel resource tracker
 * in a non-blocking best-effort fashion.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class MeasurementIngestionService implements IngestMeasurementsUseCase {

    private static final Logger log = LoggerFactory.getLogger(MeasurementIngestionService.class);

    private final IngestionTransactionService transaction;
    private final NotificationDispatchService notifications;
    private final KernelTelemetryPort telemetryPort;

    public MeasurementIngestionService(
            IngestionTransactionService transaction,
            NotificationDispatchService notifications,
            KernelTelemetryPort telemetryPort
    ) {
        this.transaction = transaction;
        this.notifications = notifications;
        this.telemetryPort = telemetryPort;
    }

    @Override
    public IngestionResult ingest(UUID objectId, Map<String, Object> values, Instant recordedAt) {
        IngestOutcome outcome = transaction.ingest(objectId, values, recordedAt);
        
        // Dispatch alerts
        for (Alert alert : outcome.alerts()) {
            notifications.dispatch(alert, outcome.recipient());
        }

        // Best-effort telemetry forwarding to Kernel
        try {
            relayTelemetryToKernel(objectId, values, recordedAt);
        } catch (Exception e) {
            log.warn("Failed to initiate telemetry relay to Kernel for objectId={}: {}", objectId, e.getMessage());
        }

        return outcome.result();
    }

    private void relayTelemetryToKernel(UUID objectId, Map<String, Object> values, Instant recordedAt) {
        UUID resourceId = telemetryPort.resolveKernelResourceId(objectId);
        if (resourceId == null) {
            return;
        }

        Instant timestamp = recordedAt != null ? recordedAt : Instant.now();

        // 1. Check for location data
        Double lat = getDoubleValue(values, "latitude", "lat");
        Double lng = getDoubleValue(values, "longitude", "lng", "lon", "long");
        if (lat != null && lng != null) {
            Double alt = getDoubleValue(values, "altitude", "alt");
            Double acc = getDoubleValue(values, "accuracy", "acc");
            Double spd = getDoubleValue(values, "speed", "spd");
            Double hdg = getDoubleValue(values, "heading", "hdg");
            KernelLocationObservation locObs = new KernelLocationObservation(
                    resourceId, lat, lng, alt, acc, spd, hdg, timestamp
            );
            telemetryPort.recordLocationObservation(locObs, null);
        }

        // 2. Check for network connectivity data
        Boolean isConnected = getBooleanValue(values, "connected", "online", "networkStatus");
        String signalType = getStringValue(values, "signalType", "networkType", "signal");
        if (isConnected != null || signalType != null) {
            Double signalStrength = getDoubleValue(values, "signalStrength", "rssi", "dbm");
            Integer dbm = signalStrength != null ? signalStrength.intValue() : null;
            KernelNetworkObservation netObs = new KernelNetworkObservation(
                    resourceId,
                    signalType != null ? signalType : "GENERIC",
                    dbm,
                    isConnected != null ? isConnected : true,
                    getStringValue(values, "ip", "ipAddress"),
                    getStringValue(values, "mac", "macAddress"),
                    timestamp
            );
            telemetryPort.recordNetworkObservation(netObs, null);
        }
    }

    private Double getDoubleValue(Map<String, Object> values, String... keys) {
        for (String key : keys) {
            Object val = values.get(key);
            if (val instanceof Number) {
                return ((Number) val).doubleValue();
            } else if (val instanceof String) {
                try {
                    return Double.parseDouble((String) val);
                } catch (NumberFormatException ignored) {}
            }
        }
        return null;
    }

    private Boolean getBooleanValue(Map<String, Object> values, String... keys) {
        for (String key : keys) {
            Object val = values.get(key);
            if (val instanceof Boolean) {
                return (Boolean) val;
            } else if (val instanceof String) {
                return Boolean.parseBoolean((String) val);
            }
        }
        return null;
    }

    private String getStringValue(Map<String, Object> values, String... keys) {
        for (String key : keys) {
            Object val = values.get(key);
            if (val != null) {
                return val.toString();
            }
        }
        return null;
    }
}

