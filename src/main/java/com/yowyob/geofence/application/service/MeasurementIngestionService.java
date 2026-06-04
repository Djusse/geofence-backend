package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.IngestionTransactionService.IngestOutcome;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.IngestionResult;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Ingestion agent (orchestration): runs the transactional ingest+evaluation, then
 * dispatches notifications for the alerts that were raised. Dispatch happens after the
 * transaction commits so external calls never hold a database transaction open.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class MeasurementIngestionService implements IngestMeasurementsUseCase {

    private final IngestionTransactionService transaction;
    private final NotificationDispatchService notifications;

    public MeasurementIngestionService(
            IngestionTransactionService transaction,
            NotificationDispatchService notifications
    ) {
        this.transaction = transaction;
        this.notifications = notifications;
    }

    @Override
    public IngestionResult ingest(UUID objectId, Map<String, Object> values, Instant recordedAt) {
        IngestOutcome outcome = transaction.ingest(objectId, values, recordedAt);
        for (Alert alert : outcome.alerts()) {
            notifications.dispatch(alert, outcome.recipient());
        }
        return outcome.result();
    }
}
