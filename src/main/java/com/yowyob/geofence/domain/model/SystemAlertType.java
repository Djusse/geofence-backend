package com.yowyob.geofence.domain.model;

/**
 * Known system alert type identifiers exposed on {@code /v1/admin/alertes-systeme}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class SystemAlertType {

    public static final String SEUIL_MESURES_MINUTE = "seuil_mesures_minute";
    public static final String SEUIL_ALERTES_JOUR = "seuil_alertes_jour";

    private SystemAlertType() {
    }
}
