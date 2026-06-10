package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;

/**
 * JPA entity for the singleton {@code system_settings} row.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Entity
@Table(name = "system_settings")
public class SystemSettingsEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private Short id;

    @Column(name = "seuil_alertes_par_jour_global", nullable = false)
    private int seuilAlertesParJourGlobal;

    @Column(name = "seuil_mesures_par_minute_global", nullable = false)
    private int seuilMesuresParMinuteGlobal;

    @Column(name = "mode_maintenance", nullable = false)
    private boolean modeMaintenance;

    @Column(name = "message_maintenance_fr", nullable = false, length = 512)
    private String messageMaintenanceFr;

    @Column(name = "message_maintenance_en", nullable = false, length = 512)
    private String messageMaintenanceEn;

    @Column(name = "email_alerte_systeme", nullable = false, length = 255)
    private String emailAlerteSysteme;

    @Column(name = "email_rapport_journalier", nullable = false, length = 255)
    private String emailRapportJournalier;

    @Column(name = "envoyer_rapport_journalier", nullable = false)
    private boolean envoyerRapportJournalier;

    @Column(name = "retention_donnees_defaut_jours", nullable = false)
    private int retentionDonneesDefautJours;

    @Column(name = "retention_logs_jours", nullable = false)
    private int retentionLogsJours;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected SystemSettingsEntity() {
    }

    public SystemSettingsEntity(
            Short id,
            int seuilAlertesParJourGlobal,
            int seuilMesuresParMinuteGlobal,
            boolean modeMaintenance,
            String messageMaintenanceFr,
            String messageMaintenanceEn,
            String emailAlerteSysteme,
            String emailRapportJournalier,
            boolean envoyerRapportJournalier,
            int retentionDonneesDefautJours,
            int retentionLogsJours,
            Instant updatedAt
    ) {
        this.id = id;
        this.seuilAlertesParJourGlobal = seuilAlertesParJourGlobal;
        this.seuilMesuresParMinuteGlobal = seuilMesuresParMinuteGlobal;
        this.modeMaintenance = modeMaintenance;
        this.messageMaintenanceFr = messageMaintenanceFr;
        this.messageMaintenanceEn = messageMaintenanceEn;
        this.emailAlerteSysteme = emailAlerteSysteme;
        this.emailRapportJournalier = emailRapportJournalier;
        this.envoyerRapportJournalier = envoyerRapportJournalier;
        this.retentionDonneesDefautJours = retentionDonneesDefautJours;
        this.retentionLogsJours = retentionLogsJours;
        this.updatedAt = updatedAt;
    }

    public Short getId() { return id; }
    public void setId(Short id) { this.id = id; }
    public int getSeuilAlertesParJourGlobal() { return seuilAlertesParJourGlobal; }
    public void setSeuilAlertesParJourGlobal(int seuilAlertesParJourGlobal) {
        this.seuilAlertesParJourGlobal = seuilAlertesParJourGlobal;
    }
    public int getSeuilMesuresParMinuteGlobal() { return seuilMesuresParMinuteGlobal; }
    public void setSeuilMesuresParMinuteGlobal(int seuilMesuresParMinuteGlobal) {
        this.seuilMesuresParMinuteGlobal = seuilMesuresParMinuteGlobal;
    }
    public boolean isModeMaintenance() { return modeMaintenance; }
    public void setModeMaintenance(boolean modeMaintenance) { this.modeMaintenance = modeMaintenance; }
    public String getMessageMaintenanceFr() { return messageMaintenanceFr; }
    public void setMessageMaintenanceFr(String messageMaintenanceFr) { this.messageMaintenanceFr = messageMaintenanceFr; }
    public String getMessageMaintenanceEn() { return messageMaintenanceEn; }
    public void setMessageMaintenanceEn(String messageMaintenanceEn) { this.messageMaintenanceEn = messageMaintenanceEn; }
    public String getEmailAlerteSysteme() { return emailAlerteSysteme; }
    public void setEmailAlerteSysteme(String emailAlerteSysteme) { this.emailAlerteSysteme = emailAlerteSysteme; }
    public String getEmailRapportJournalier() { return emailRapportJournalier; }
    public void setEmailRapportJournalier(String emailRapportJournalier) {
        this.emailRapportJournalier = emailRapportJournalier;
    }
    public boolean isEnvoyerRapportJournalier() { return envoyerRapportJournalier; }
    public void setEnvoyerRapportJournalier(boolean envoyerRapportJournalier) {
        this.envoyerRapportJournalier = envoyerRapportJournalier;
    }
    public int getRetentionDonneesDefautJours() { return retentionDonneesDefautJours; }
    public void setRetentionDonneesDefautJours(int retentionDonneesDefautJours) {
        this.retentionDonneesDefautJours = retentionDonneesDefautJours;
    }
    public int getRetentionLogsJours() { return retentionLogsJours; }
    public void setRetentionLogsJours(int retentionLogsJours) { this.retentionLogsJours = retentionLogsJours; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
}
