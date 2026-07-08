package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.AlertNotFoundException;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertStatus;
import com.yowyob.geofence.domain.model.AlertSummary;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.RuleType;
import com.yowyob.geofence.domain.model.RuleViolation;
import com.yowyob.geofence.domain.model.Severity;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.AlertPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertQueryServiceTest {

    private AlertPersistencePort alerts;
    private AlertQueryService service;
    private UUID alertId;

    @BeforeEach
    void setUp() {
        alerts = mock(AlertPersistencePort.class);
        service = new AlertQueryService(alerts);
        when(alerts.save(any())).thenAnswer(inv -> inv.getArgument(0));
        alertId = UUID.randomUUID();
    }

    private Alert sampleAlert() {
        ObjectParameter param = new NumericParameter(UUID.randomUUID(), UUID.randomUUID(), "temp", "{}", java.math.BigDecimal.ONE, Instant.now(), Instant.now());
        Alert a = Alert.raise(UUID.randomUUID(), UUID.randomUUID(), param, UUID.randomUUID(), UUID.randomUUID(), UserRole.DEVELOPER,
                new RuleViolation(RuleType.SIMPLE_THRESHOLD, Severity.WARNING, "25", "above"));
        return a;
    }

    @Test
    void markReadUpdatesStatus() {
        Alert a = sampleAlert();
        when(alerts.findById(a.id())).thenReturn(Optional.of(a));
        Alert result = service.markRead(a.id());
        assertThat(result.status()).isEqualTo(AlertStatus.READ);
        assertThat(result.readAt()).isNotNull();
    }

    @Test
    void markReadThrowsWhenMissing() {
        when(alerts.findById(alertId)).thenReturn(Optional.empty());
        assertThatThrownBy(() -> service.markRead(alertId)).isInstanceOf(AlertNotFoundException.class);
    }

    @Test
    void markUnreadResetsStatus() {
        Alert a = sampleAlert();
        a.markRead();
        when(alerts.findById(a.id())).thenReturn(Optional.of(a));
        Alert result = service.markUnread(a.id());
        assertThat(result.status()).isEqualTo(AlertStatus.UNREAD);
        assertThat(result.readAt()).isNull();
    }

    @Test
    void summaryComputesReadFromTotalMinusUnread() {
        when(alerts.countByFilter(any())).thenReturn(10L);
        when(alerts.countByFilterAndStatus(any(), eq(AlertStatus.UNREAD))).thenReturn(4L);
        AlertSummary summary = service.summary(AlertFilter.empty());
        assertThat(summary.total()).isEqualTo(10);
        assertThat(summary.unread()).isEqualTo(4);
        assertThat(summary.read()).isEqualTo(6);
    }

    @Test
    void markAllReadProcessesUnread() {
        when(alerts.findByFilter(any(), anyInt(), anyInt())).thenReturn(List.of(sampleAlert(), sampleAlert()));
        long updated = service.markAllRead(AlertFilter.empty());
        assertThat(updated).isEqualTo(2);
        verify(alerts, org.mockito.Mockito.times(2)).save(any());
    }

    @Test
    void deleteRemovesExistingAlert() {
        Alert a = sampleAlert();
        when(alerts.findById(a.id())).thenReturn(Optional.of(a));
        service.delete(a.id());
        verify(alerts).deleteById(a.id());
    }
}
