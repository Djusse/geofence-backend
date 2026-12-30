package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.SystemSettings;
import com.yowyob.geofence.domain.port.out.SystemSettingsPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Map;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class V1SystemSettingsServiceTest {

    private SystemSettingsPersistencePort system_settings_persistence_port;
    private V1SystemSettingsService v1_system_settings_service;

    @BeforeEach
    void setUp() {
        system_settings_persistence_port = mock(SystemSettingsPersistencePort.class);
        v1_system_settings_service = new V1SystemSettingsService(system_settings_persistence_port);
    }

    @Test
    void toV1_initializesDefaultsWhenRowMissing() {
        when(system_settings_persistence_port.findSingleton()).thenReturn(Optional.empty());
        when(system_settings_persistence_port.save(any(SystemSettings.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = v1_system_settings_service.toV1();

        assertThat(result.seuilAlertesParJourGlobal()).isEqualTo(10000);
        assertThat(result.emailAlerteSysteme()).isEqualTo("admin@yowfencer.com");
        verify(system_settings_persistence_port).save(any(SystemSettings.class));
    }

    @Test
    void updateFromMap_persistsPartialChanges() {
        SystemSettings existing = SystemSettings.createDefaults();
        when(system_settings_persistence_port.findSingleton()).thenReturn(Optional.of(existing));
        when(system_settings_persistence_port.save(any(SystemSettings.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        var result = v1_system_settings_service.updateFromMap(Map.of(
                "seuilAlertesParJourGlobal", 12000,
                "modeMaintenance", true
        ));

        assertThat(result.seuilAlertesParJourGlobal()).isEqualTo(12000);
        assertThat(result.modeMaintenance()).isTrue();
        assertThat(result.seuilMesuresParMinuteGlobal()).isEqualTo(existing.seuilMesuresParMinuteGlobal());
        verify(system_settings_persistence_port).save(any(SystemSettings.class));
    }
}
