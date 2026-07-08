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
}
