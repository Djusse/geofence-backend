package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * System-wide configuration for SuperAdmin.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record ParametresSystemeV1(
        int seuilAlertesParJourGlobal,
        int seuilMesuresParMinuteGlobal,
        boolean modeMaintenance,
        String messageMaintenanceFr,
        String messageMaintenanceEn,
        String emailAlerteSysteme,
        String emailRapportJournalier,
        boolean envoyerRapportJournalier,
        int retentionDonneesDefautJours,
        int retentionLogsJours
) {
}
