package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

/**
 * User preferences exposed on {@code /v1} routes.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PreferencesUtilisateurV1(
        String langue,
        String fuseauHoraire,
        boolean notificationsEmail,
        boolean resumeJournalier,
        String theme
) {
}
