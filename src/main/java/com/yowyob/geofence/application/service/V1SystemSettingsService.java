package com.yowyob.geofence.application.service;

import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametresSystemeV1;
import org.springframework.stereotype.Component;

import java.util.Map;

/**
 * Mutable system-wide settings exposed on {@code /v1/admin/parametres}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class V1SystemSettingsService {

    private volatile int seuil_alertes_par_jour_global = 10000;
    private volatile int seuil_mesures_par_minute_global = 50000;
    private volatile boolean mode_maintenance = false;
    private volatile String message_maintenance_fr = "Maintenance en cours.";
    private volatile String message_maintenance_en = "Maintenance in progress.";
    private volatile String email_alerte_systeme = "ops@geofence.io";
    private volatile String email_rapport_journalier = "admin@geofence.io";
    private volatile boolean envoyer_rapport_journalier = true;
    private volatile int retention_donnees_defaut_jours = 90;
    private volatile int retention_logs_jours = 30;

    public ParametresSysteme snapshot() {
        return new ParametresSysteme(
                seuil_alertes_par_jour_global,
                seuil_mesures_par_minute_global,
                mode_maintenance,
                message_maintenance_fr,
                message_maintenance_en,
                email_alerte_systeme,
                email_rapport_journalier,
                envoyer_rapport_journalier,
                retention_donnees_defaut_jours,
                retention_logs_jours
        );
    }

    public ParametresSysteme update(ParametresSysteme updates) {
        if (updates.seuilAlertesParJourGlobal() != null) {
            seuil_alertes_par_jour_global = updates.seuilAlertesParJourGlobal();
        }
        if (updates.seuilMesuresParMinuteGlobal() != null) {
            seuil_mesures_par_minute_global = updates.seuilMesuresParMinuteGlobal();
        }
        if (updates.modeMaintenance() != null) {
            mode_maintenance = updates.modeMaintenance();
        }
        if (updates.messageMaintenanceFr() != null) {
            message_maintenance_fr = updates.messageMaintenanceFr();
        }
        if (updates.messageMaintenanceEn() != null) {
            message_maintenance_en = updates.messageMaintenanceEn();
        }
        if (updates.emailAlerteSysteme() != null) {
            email_alerte_systeme = updates.emailAlerteSysteme();
        }
        if (updates.emailRapportJournalier() != null) {
            email_rapport_journalier = updates.emailRapportJournalier();
        }
        if (updates.envoyerRapportJournalier() != null) {
            envoyer_rapport_journalier = updates.envoyerRapportJournalier();
        }
        if (updates.retentionDonneesDefautJours() != null) {
            retention_donnees_defaut_jours = updates.retentionDonneesDefautJours();
        }
        if (updates.retentionLogsJours() != null) {
            retention_logs_jours = updates.retentionLogsJours();
        }
        return snapshot();
    }

    public ParametresSystemeV1 toV1() {
        ParametresSysteme settings = snapshot();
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

    public ParametresSystemeV1 updateFromMap(Map<String, Object> body) {
        update(new ParametresSysteme(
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
        return toV1();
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

    public record ParametresSysteme(
            Integer seuilAlertesParJourGlobal,
            Integer seuilMesuresParMinuteGlobal,
            Boolean modeMaintenance,
            String messageMaintenanceFr,
            String messageMaintenanceEn,
            String emailAlerteSysteme,
            String emailRapportJournalier,
            Boolean envoyerRapportJournalier,
            Integer retentionDonneesDefautJours,
            Integer retentionLogsJours
    ) {
    }
}
