package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.IngestionTransactionService.IngestOutcome;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.IngestionResult;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.UserRole;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MeasurementIngestionServiceTest {

    @Test
    void dispatchesNotificationForEachRaisedAlert() {
        IngestionTransactionService transaction = mock(IngestionTransactionService.class);
        NotificationDispatchService notifications = mock(NotificationDispatchService.class);
        com.yowyob.geofence.domain.port.out.KernelTelemetryPort telemetryPort = mock(com.yowyob.geofence.domain.port.out.KernelTelemetryPort.class);
        MeasurementIngestionService service = new MeasurementIngestionService(transaction, notifications, telemetryPort);

        UUID objectId = UUID.randomUUID();
        ObjectParameter param = new NumericParameter(UUID.randomUUID(), objectId, "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        Alert a1 = Alert.raise(objectId, UUID.randomUUID(), param, null, null, UserRole.DEVELOPER,
                new RuleViolation(RuleType.SIMPLE_THRESHOLD, Severity.WARNING, "25", "above"));
        Alert a2 = Alert.raise(objectId, UUID.randomUUID(), param, null, null, UserRole.DEVELOPER,
                new RuleViolation(RuleType.TREND, Severity.WARNING, "30", "trend"));
        ResolvedRecipient recipient = ResolvedRecipient.none(UUID.randomUUID());
        IngestionResult result = new IngestionResult(
                objectId, List.of("temp"), List.of("temp"), List.of(), List.of(), List.of(), 2, Instant.now()
        );
        when(transaction.ingest(any(), any(), any())).thenReturn(new IngestOutcome(result, List.of(a1, a2), recipient));

        IngestionResult out = service.ingest(objectId, Map.of("temp", 25), null);

        assertThat(out.alertsRaised()).isEqualTo(2);
        verify(notifications, times(2)).dispatch(any(), any());
    }

    /** P7 : une livraison webhook lente ne doit pas retarder la réponse d'ingestion. */
    @Test
    void ingestReturnsWithoutWaitingForSlowNotificationDelivery() throws Exception {
        IngestionTransactionService transaction = mock(IngestionTransactionService.class);
        NotificationDispatchService notifications = mock(NotificationDispatchService.class);
        com.yowyob.geofence.domain.port.out.KernelTelemetryPort telemetryPort = mock(com.yowyob.geofence.domain.port.out.KernelTelemetryPort.class);
        java.util.concurrent.CountDownLatch release = new java.util.concurrent.CountDownLatch(1);
        java.util.concurrent.CountDownLatch dispatched = new java.util.concurrent.CountDownLatch(1);
        org.mockito.Mockito.doAnswer(inv -> {
            release.await(5, java.util.concurrent.TimeUnit.SECONDS);
            dispatched.countDown();
            return inv.getArgument(0);
        }).when(notifications).dispatch(any(), any());

        java.util.concurrent.ExecutorService pool = java.util.concurrent.Executors.newFixedThreadPool(2);
        try {
            MeasurementIngestionService service =
                    new MeasurementIngestionService(transaction, notifications, telemetryPort, pool);

            UUID objectId = UUID.randomUUID();
            ObjectParameter param = new NumericParameter(UUID.randomUUID(), objectId, "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
            Alert alert = Alert.raise(objectId, UUID.randomUUID(), param, null, null, UserRole.DEVELOPER,
                    new RuleViolation(RuleType.SIMPLE_THRESHOLD, Severity.CRITICAL, "25", "above"));
            IngestionResult result = new IngestionResult(
                    objectId, List.of("temp"), List.of("temp"), List.of(), List.of(), List.of(), 1, Instant.now()
            );
            when(transaction.ingest(any(), any(), any()))
                    .thenReturn(new IngestOutcome(result, List.of(alert), ResolvedRecipient.none(UUID.randomUUID())));

            IngestionResult out = service.ingest(objectId, Map.of("temp", 25), null);

            // ingest() est revenu alors que la livraison est encore bloquée.
            assertThat(out.alertsRaised()).isEqualTo(1);
            assertThat(dispatched.getCount()).isEqualTo(1);

            release.countDown();
            assertThat(dispatched.await(5, java.util.concurrent.TimeUnit.SECONDS)).isTrue();
        } finally {
            release.countDown();
            pool.shutdownNow();
        }
    }
}
