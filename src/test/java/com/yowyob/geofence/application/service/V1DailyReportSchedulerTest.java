package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.model.AlertSummary;
import com.yowyob.geofence.domain.model.SystemSettings;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.CroissanceInscriptionV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesGlobalesV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.TendanceJournaliereV1;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

class V1DailyReportSchedulerTest {

    private final V1SystemSettingsService settings = mock(V1SystemSettingsService.class);
    private final V1PlatformStatsService stats = mock(V1PlatformStatsService.class);
    private final ManageAlertsUseCase alerts = mock(ManageAlertsUseCase.class);
    private final EmailSenderPort email = mock(EmailSenderPort.class);
    private final V1DailyReportScheduler scheduler =
            new V1DailyReportScheduler(settings, stats, alerts, email, mock(UserPersistencePort.class), "http://localhost:3000/");

    @Test
    void sendsYesterdaysFiguresToTheConfiguredAddress() {
        String yesterday = LocalDate.now(ZoneOffset.UTC).minusDays(1).toString();
        when(settings.loadOrInitialize()).thenReturn(SystemSettings.createDefaults());
        when(alerts.summary(any())).thenReturn(new AlertSummary(7, 3, 4));
        when(stats.computeGlobalStats()).thenReturn(new StatistiquesGlobalesV1(
                2, 5, 40, 999, 999, 1,
                List.of(new CroissanceInscriptionV1(yesterday, 1, 2)),
                List.of(new TendanceJournaliereV1(yesterday, 1234)),
                List.of()));

        scheduler.sendDailyReport();

        ArgumentCaptor<String> text = ArgumentCaptor.forClass(String.class);
        verify(email).sendHtml(eq("admin@yowfencer.com"), anyString(), anyString(), text.capture());
        assertThat(text.getValue())
                .contains("Mesures reçues : 1234", "Alertes déclenchées : 7", "Nouveaux particuliers : 2")
                .doesNotContain("999");
    }

    @Test
    void sendsNothingWhenDisabled() {
        when(settings.loadOrInitialize()).thenReturn(SystemSettings.createDefaults().withUpdates(
                new SystemSettings.SystemSettingsUpdates(
                        null, null, null, null, null, null, null, false, null, null)));

        scheduler.sendDailyReport();

        verifyNoInteractions(email);
    }
}
