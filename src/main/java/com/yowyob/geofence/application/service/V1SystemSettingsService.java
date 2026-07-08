package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.SystemSettings;
import com.yowyob.geofence.domain.port.out.SystemSettingsPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametresSystemeV1;
import org.springframework.stereotype.Service;

import java.util.Map;

/**
 * Application service for system-wide settings exposed on {@code /v1/admin/parametres}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1SystemSettingsService {

    private final SystemSettingsPersistencePort system_settings_persistence_port;

    public V1SystemSettingsService(SystemSettingsPersistencePort system_settings_persistence_port) {
        this.system_settings_persistence_port = system_settings_persistence_port;
    }

    public ParametresSystemeV1 toV1() {
        return toV1(loadOrInitialize());
    }

    public ParametresSystemeV1 updateFromMap(Map<String, Object> body) {
        SystemSettings current = loadOrInitialize();
        SystemSettings updated = current.withUpdates(new SystemSettings.SystemSettingsUpdates(
                intOrNull(body, "seuilAlertesParJourGlobal"),
                intOrNull(body, "seuilMesuresParMinuteGlobal"),
                boolOrNull(body, "modeMaintenance"),
                stringOrNull(body, "messageMaintenanceFr"),
                stringOrNull(body, "messageMaintenanceEn"),
                stringOrNull(body, "emailAlerteSysteme"),
                stringOrNull(body, "emailRapportJournalier"),
                boolOrNull(body, "envoyerRapportJournalier"),
                intOrNull(body, "retentionDonneesDefautJours"),
                intOrNull(body, "retentionLogsJours")
        ));
        return toV1(system_settings_persistence_port.save(updated));
    }

    public SystemSettings loadOrInitialize() {
        return system_settings_persistence_port.findSingleton()
                .orElseGet(() -> system_settings_persistence_port.save(SystemSettings.createDefaults()));
    }

    private static ParametresSystemeV1 toV1(SystemSettings settings) {
        return new ParametresSystemeV1(
                settings.seuilAlertesParJourGlobal(),
                settings.seuilMesuresParMinuteGlobal(),
                settings.modeMaintenance(),
                settings.messageMaintenanceFr(),
                settings.messageMaintenanceEn(),
                settings.emailAlerteSysteme(),
                settings.emailRapportJournalier(),
                settings.envoyerRapportJournalier(),
                settings.retentionDonneesDefautJours(),
                settings.retentionLogsJours()
        );
    }

    private static Integer intOrNull(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value instanceof Number number ? number.intValue() : null;
    }

    private static Boolean boolOrNull(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value instanceof Boolean bool ? bool : null;
    }

    private static String stringOrNull(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value instanceof String string ? string : null;
    }
}
