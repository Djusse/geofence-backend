package com.yowyob.geofence.domain.model;

import java.time.Instant;

/**
 * Singleton platform-wide configuration managed by SuperAdmin.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class SystemSettings {

    public static final short SINGLETON_ID = 1;

    private final short id;
    private final int seuil_alertes_par_jour_global;
    private final int seuil_mesures_par_minute_global;
    private final boolean mode_maintenance;
    private final String message_maintenance_fr;
    private final String message_maintenance_en;
    private final String email_alerte_systeme;
    private final String email_rapport_journalier;
    private final boolean envoyer_rapport_journalier;
    private final int retention_donnees_defaut_jours;
    private final int retention_logs_jours;
    private final Instant updated_at;

    public SystemSettings(
            short id,
            int seuil_alertes_par_jour_global,
            int seuil_mesures_par_minute_global,
            boolean mode_maintenance,
            String message_maintenance_fr,
            String message_maintenance_en,
            String email_alerte_systeme,
            String email_rapport_journalier,
            boolean envoyer_rapport_journalier,
            int retention_donnees_defaut_jours,
            int retention_logs_jours,
            Instant updated_at
    ) {
        if (id != SINGLETON_ID) {
            throw new IllegalArgumentException("System settings row id must be " + SINGLETON_ID);
        }
        if (message_maintenance_fr == null || message_maintenance_fr.isBlank()) {
            throw new IllegalArgumentException("French maintenance message cannot be blank");
        }
        if (message_maintenance_en == null || message_maintenance_en.isBlank()) {
            throw new IllegalArgumentException("English maintenance message cannot be blank");
        }
        if (email_alerte_systeme == null || email_alerte_systeme.isBlank()) {
            throw new IllegalArgumentException("System alert email cannot be blank");
        }
        if (email_rapport_journalier == null || email_rapport_journalier.isBlank()) {
            throw new IllegalArgumentException("Daily report email cannot be blank");
        }
        if (seuil_alertes_par_jour_global <= 0) {
            throw new IllegalArgumentException("Global daily alert threshold must be positive");
        }
        if (seuil_mesures_par_minute_global <= 0) {
            throw new IllegalArgumentException("Global measures-per-minute threshold must be positive");
        }
        if (retention_donnees_defaut_jours <= 0) {
            throw new IllegalArgumentException("Default data retention must be positive");
        }
        if (retention_logs_jours <= 0) {
            throw new IllegalArgumentException("Log retention must be positive");
        }
        if (updated_at == null) {
            throw new IllegalArgumentException("Updated timestamp cannot be null");
        }
        this.id = id;
        this.seuil_alertes_par_jour_global = seuil_alertes_par_jour_global;
        this.seuil_mesures_par_minute_global = seuil_mesures_par_minute_global;
        this.mode_maintenance = mode_maintenance;
        this.message_maintenance_fr = message_maintenance_fr.trim();
        this.message_maintenance_en = message_maintenance_en.trim();
        this.email_alerte_systeme = email_alerte_systeme.trim();
        this.email_rapport_journalier = email_rapport_journalier.trim();
        this.envoyer_rapport_journalier = envoyer_rapport_journalier;
        this.retention_donnees_defaut_jours = retention_donnees_defaut_jours;
        this.retention_logs_jours = retention_logs_jours;
        this.updated_at = updated_at;
    }

    public static SystemSettings createDefaults() {
        Instant now = Instant.now();
        return new SystemSettings(
                SINGLETON_ID,
                10000,
                50000,
                false,
                "Maintenance en cours.",
                "Maintenance in progress.",
                "admin@yowfencer.com",
                "admin@yowfencer.com",
                true,
                90,
                30,
                now
        );
    }

    public SystemSettings withUpdates(SystemSettingsUpdates updates) {
        return new SystemSettings(
                id,
                updates.seuilAlertesParJourGlobal() != null
                        ? updates.seuilAlertesParJourGlobal()
                        : seuil_alertes_par_jour_global,
                updates.seuilMesuresParMinuteGlobal() != null
                        ? updates.seuilMesuresParMinuteGlobal()
                        : seuil_mesures_par_minute_global,
                updates.modeMaintenance() != null ? updates.modeMaintenance() : mode_maintenance,
                updates.messageMaintenanceFr() != null ? updates.messageMaintenanceFr() : message_maintenance_fr,
                updates.messageMaintenanceEn() != null ? updates.messageMaintenanceEn() : message_maintenance_en,
                updates.emailAlerteSysteme() != null ? updates.emailAlerteSysteme() : email_alerte_systeme,
                updates.emailRapportJournalier() != null ? updates.emailRapportJournalier() : email_rapport_journalier,
                updates.envoyerRapportJournalier() != null
                        ? updates.envoyerRapportJournalier()
                        : envoyer_rapport_journalier,
                updates.retentionDonneesDefautJours() != null
                        ? updates.retentionDonneesDefautJours()
                        : retention_donnees_defaut_jours,
                updates.retentionLogsJours() != null ? updates.retentionLogsJours() : retention_logs_jours,
                Instant.now()
        );
    }

    public short id() { return id; }
    public int seuilAlertesParJourGlobal() { return seuil_alertes_par_jour_global; }
    public int seuilMesuresParMinuteGlobal() { return seuil_mesures_par_minute_global; }
    public boolean modeMaintenance() { return mode_maintenance; }
    public String messageMaintenanceFr() { return message_maintenance_fr; }
    public String messageMaintenanceEn() { return message_maintenance_en; }
    public String emailAlerteSysteme() { return email_alerte_systeme; }
    public String emailRapportJournalier() { return email_rapport_journalier; }
    public boolean envoyerRapportJournalier() { return envoyer_rapport_journalier; }
    public int retentionDonneesDefautJours() { return retention_donnees_defaut_jours; }
    public int retentionLogsJours() { return retention_logs_jours; }
    public Instant updatedAt() { return updated_at; }

    public record SystemSettingsUpdates(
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
