package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.IngestionTransactionService.IngestOutcome;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.IngestionResult;
import com.yowyob.geofence.domain.model.KernelLocationObservation;
import com.yowyob.geofence.domain.model.KernelNetworkObservation;
import com.yowyob.geofence.config.NotificationExecutorConfig;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import com.yowyob.geofence.domain.port.out.KernelTelemetryPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.Executor;

/**
 * Ingestion agent (orchestration): runs the transactional ingest+evaluation, then
 * dispatches notifications for the alerts that were raised. Dispatch happens after the
 * transaction commits so external calls never hold a database transaction open.
 *
 * <p>Dispatch and Kernel telemetry relay are submitted to a dedicated executor (P7): a
 * failing webhook receiver used to add ~11 s to the ingestion response because retries and
 * backoff sleeps ran on the request thread.</p>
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
    private final Executor notification_executor;

    @Autowired
    public MeasurementIngestionService(
            IngestionTransactionService transaction,
            NotificationDispatchService notifications,
            KernelTelemetryPort telemetryPort,
            @Qualifier(NotificationExecutorConfig.NOTIFICATION_EXECUTOR) Executor notification_executor
    ) {
        this.transaction = transaction;
        this.notifications = notifications;
        this.telemetryPort = telemetryPort;
        this.notification_executor = notification_executor;
    }

    /**
     * Convenience constructor delivering notifications on the calling thread. Kept for unit
     * tests and for callers that do not have an executor configured.
     */
    public MeasurementIngestionService(
            IngestionTransactionService transaction,
            NotificationDispatchService notifications,
            KernelTelemetryPort telemetryPort
    ) {
        this(transaction, notifications, telemetryPort, Runnable::run);
    }

    @Override
    public IngestionResult ingest(UUID objectId, Map<String, Object> values, Instant recordedAt) {
        IngestOutcome outcome = transaction.ingest(objectId, values, recordedAt);

        // P7 : la livraison des alertes ne doit pas bloquer la réponse d'ingestion.
        for (Alert alert : outcome.alerts()) {
            dispatchAsync(alert, outcome.recipient());
        }

        // Best-effort telemetry forwarding to Kernel, hors du thread de requête.
        relayTelemetryAsync(objectId, values, recordedAt);

        return outcome.result();
    }

    private void dispatchAsync(Alert alert, com.yowyob.geofence.domain.model.ResolvedRecipient recipient) {
        try {
            notification_executor.execute(() -> {
                try {
                    notifications.dispatch(alert, recipient);
                } catch (Exception e) {
                    log.error("Alert notification failed for alert {}: {}", alert.id(), e.getMessage(), e);
                }
            });
        } catch (RuntimeException e) {
            log.error("Could not schedule notification for alert {}: {}", alert.id(), e.getMessage(), e);
        }
    }

    private void relayTelemetryAsync(UUID objectId, Map<String, Object> values, Instant recordedAt) {
        try {
            notification_executor.execute(() -> {
                try {
                    relayTelemetryToKernel(objectId, values, recordedAt);
                } catch (Exception e) {
                    log.warn("Failed to initiate telemetry relay to Kernel for objectId={}: {}",
                            objectId, e.getMessage());
                }
            });
        } catch (RuntimeException e) {
            log.warn("Could not schedule telemetry relay for objectId={}: {}", objectId, e.getMessage());
        }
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

