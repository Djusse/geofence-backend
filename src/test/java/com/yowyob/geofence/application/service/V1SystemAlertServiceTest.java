package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.model.AlertSummary;
import com.yowyob.geofence.domain.model.SystemAlert;
import com.yowyob.geofence.domain.model.SystemAlertType;
import com.yowyob.geofence.domain.model.SystemSettings;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.SystemAlertPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class V1SystemAlertServiceTest {

    private V1SystemSettingsService v1_system_settings_service;
    private ParameterMeasurementPersistencePort measurement_persistence_port;
    private ManageAlertsUseCase manage_alerts_use_case;
    private SystemAlertPersistencePort system_alert_persistence_port;
    private EmailSenderPort email_sender_port;
    private V1SystemAlertService v1_system_alert_service;

    @BeforeEach
    void setUp() {
        v1_system_settings_service = mock(V1SystemSettingsService.class);
        measurement_persistence_port = mock(ParameterMeasurementPersistencePort.class);
        manage_alerts_use_case = mock(ManageAlertsUseCase.class);
        system_alert_persistence_port = mock(SystemAlertPersistencePort.class);
        email_sender_port = mock(EmailSenderPort.class);
        v1_system_alert_service = new V1SystemAlertService(
                v1_system_settings_service,
                measurement_persistence_port,
                manage_alerts_use_case,
                system_alert_persistence_port,
                email_sender_port,
                mock(UserPersistencePort.class),
                "http://localhost:3000"
        );
    }

    @Test
    void evaluateThresholds_opensAlertAndNotifiesWhenMeasureRateExceeded() {
        SystemSettings settings = SystemSettings.createDefaults();
        when(v1_system_settings_service.loadOrInitialize()).thenReturn(settings);
        when(measurement_persistence_port.sumOccurrenceCountBetween(any(), any())).thenReturn(60_000L);
        when(manage_alerts_use_case.summary(any())).thenReturn(new AlertSummary(0, 0, 0));
        when(system_alert_persistence_port.findOpenByType(SystemAlertType.SEUIL_MESURES_MINUTE))
                .thenReturn(Optional.empty());
        when(system_alert_persistence_port.findOpenByType(SystemAlertType.SEUIL_ALERTES_JOUR))
                .thenReturn(Optional.empty());
        when(system_alert_persistence_port.save(any(SystemAlert.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(system_alert_persistence_port.findRecent(anyInt())).thenReturn(List.of());

        v1_system_alert_service.listAndEvaluate();

        ArgumentCaptor<SystemAlert> alertCaptor = ArgumentCaptor.forClass(SystemAlert.class);
        verify(system_alert_persistence_port, times(2)).save(alertCaptor.capture());
        assertThat(alertCaptor.getAllValues().get(0).alertType()).isEqualTo(SystemAlertType.SEUIL_MESURES_MINUTE);
        assertThat(alertCaptor.getAllValues().get(0).isOpen()).isTrue();
        verify(email_sender_port).sendHtml(
                eq(settings.emailAlerteSysteme()),
                anyString(),
                anyString(),
                anyString()
        );
    }

    @Test
    void evaluateThresholds_resolvesOpenAlertWhenTrafficReturnsToNormal() {
        SystemSettings settings = SystemSettings.createDefaults();
        when(v1_system_settings_service.loadOrInitialize()).thenReturn(settings);
        when(measurement_persistence_port.sumOccurrenceCountBetween(any(), any())).thenReturn(10L);
        when(manage_alerts_use_case.summary(any())).thenReturn(new AlertSummary(5, 2, 3));
        SystemAlert open_alert = SystemAlert.open(
                SystemAlertType.SEUIL_MESURES_MINUTE,
                "test",
                "plateforme",
                60_000,
                50_000
        );
        when(system_alert_persistence_port.findOpenByType(SystemAlertType.SEUIL_MESURES_MINUTE))
                .thenReturn(Optional.of(open_alert));
        when(system_alert_persistence_port.findOpenByType(SystemAlertType.SEUIL_ALERTES_JOUR))
                .thenReturn(Optional.empty());
        when(system_alert_persistence_port.save(any(SystemAlert.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));
        when(system_alert_persistence_port.findRecent(anyInt())).thenReturn(List.of());

        v1_system_alert_service.evaluateThresholds();

        ArgumentCaptor<SystemAlert> alertCaptor = ArgumentCaptor.forClass(SystemAlert.class);
        verify(system_alert_persistence_port).save(alertCaptor.capture());
        assertThat(alertCaptor.getValue().statut()).isEqualTo(SystemAlert.STATUT_RESOLU);
        verify(email_sender_port, never()).sendHtml(anyString(), anyString(), anyString(), anyString());
    }
}
