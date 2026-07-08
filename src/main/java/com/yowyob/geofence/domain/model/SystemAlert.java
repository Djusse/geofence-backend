package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Platform-wide operational alert for SuperAdmin monitoring.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class SystemAlert {

    public static final String STATUT_OUVERT = "ouvert";
    public static final String STATUT_RESOLU = "resolu";

    private final UUID id;
    private final String alert_type;
    private final String message;
    private final String cible;
    private final String statut;
    private final long current_value;
    private final long threshold_value;
    private final Instant created_at;
    private final Instant updated_at;
    private final Instant resolved_at;
    private final Instant last_notified_at;

    public SystemAlert(
            UUID id,
            String alert_type,
            String message,
            String cible,
            String statut,
            long current_value,
            long threshold_value,
            Instant created_at,
            Instant updated_at,
            Instant resolved_at,
            Instant last_notified_at
    ) {
        if (id == null) {
            throw new IllegalArgumentException("System alert ID cannot be null");
        }
        if (alert_type == null || alert_type.isBlank()) {
            throw new IllegalArgumentException("System alert type cannot be blank");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("System alert message cannot be blank");
        }
        if (cible == null || cible.isBlank()) {
            throw new IllegalArgumentException("System alert target cannot be blank");
        }
        if (statut == null || statut.isBlank()) {
            throw new IllegalArgumentException("System alert status cannot be blank");
        }
        if (created_at == null || updated_at == null) {
            throw new IllegalArgumentException("System alert timestamps cannot be null");
        }
        this.id = id;
        this.alert_type = alert_type.trim();
        this.message = message.trim();
        this.cible = cible.trim();
        this.statut = statut.trim();
        this.current_value = current_value;
        this.threshold_value = threshold_value;
        this.created_at = created_at;
        this.updated_at = updated_at;
        this.resolved_at = resolved_at;
        this.last_notified_at = last_notified_at;
    }

    public static SystemAlert open(
            String alert_type,
            String message,
            String cible,
            long current_value,
            long threshold_value
    ) {
        Instant now = Instant.now();
        return new SystemAlert(
                UUID.randomUUID(),
                alert_type,
                message,
                cible,
                STATUT_OUVERT,
                current_value,
                threshold_value,
                now,
                now,
                null,
                null
        );
    }

    public SystemAlert withMetrics(long current_value, long threshold_value, String message) {
        return new SystemAlert(
                id,
                alert_type,
                message,
                cible,
                statut,
                current_value,
                threshold_value,
                created_at,
                Instant.now(),
                resolved_at,
                last_notified_at
        );
    }

    public SystemAlert markNotified() {
        Instant now = Instant.now();
        return new SystemAlert(
                id,
                alert_type,
                message,
                cible,
                statut,
                current_value,
                threshold_value,
                created_at,
                now,
                resolved_at,
                now
        );
    }

    public SystemAlert resolve() {
        Instant now = Instant.now();
        return new SystemAlert(
                id,
                alert_type,
                message,
                cible,
                STATUT_RESOLU,
                current_value,
                threshold_value,
                created_at,
                now,
                now,
                last_notified_at
        );
    }

    public boolean isOpen() {
        return STATUT_OUVERT.equals(statut);
    }

    public UUID id() { return id; }
    public String alertType() { return alert_type; }
    public String message() { return message; }
    public String cible() { return cible; }
    public String statut() { return statut; }
    public long currentValue() { return current_value; }
    public long thresholdValue() { return threshold_value; }
    public Instant createdAt() { return created_at; }
    public Instant updatedAt() { return updated_at; }
    public Instant resolvedAt() { return resolved_at; }
    public Instant lastNotifiedAt() { return last_notified_at; }
}
