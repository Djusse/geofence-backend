package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for SuperAdmin system alerts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Entity
@Table(name = "system_alerts")
public class SystemAlertEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "alert_type", nullable = false, length = 64)
    private String alertType;

    @Column(name = "message", nullable = false, length = 500)
    private String message;

    @Column(name = "cible", nullable = false, length = 255)
    private String cible;

    @Column(name = "statut", nullable = false, length = 20)
    private String statut;

    @Column(name = "current_value", nullable = false)
    private long currentValue;

    @Column(name = "threshold_value", nullable = false)
    private long thresholdValue;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "resolved_at")
    private Instant resolvedAt;

    @Column(name = "last_notified_at")
    private Instant lastNotifiedAt;

    protected SystemAlertEntity() {
    }

    public SystemAlertEntity(
            UUID id,
            String alertType,
            String message,
            String cible,
            String statut,
            long currentValue,
            long thresholdValue,
            Instant createdAt,
            Instant updatedAt,
            Instant resolvedAt,
            Instant lastNotifiedAt
    ) {
        this.id = id;
        this.alertType = alertType;
        this.message = message;
        this.cible = cible;
        this.statut = statut;
        this.currentValue = currentValue;
        this.thresholdValue = thresholdValue;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.resolvedAt = resolvedAt;
        this.lastNotifiedAt = lastNotifiedAt;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public String getAlertType() { return alertType; }
    public void setAlertType(String alertType) { this.alertType = alertType; }
    public String getMessage() { return message; }
    public void setMessage(String message) { this.message = message; }
    public String getCible() { return cible; }
    public void setCible(String cible) { this.cible = cible; }
    public String getStatut() { return statut; }
    public void setStatut(String statut) { this.statut = statut; }
    public long getCurrentValue() { return currentValue; }
    public void setCurrentValue(long currentValue) { this.currentValue = currentValue; }
    public long getThresholdValue() { return thresholdValue; }
    public void setThresholdValue(long thresholdValue) { this.thresholdValue = thresholdValue; }
    public Instant getCreatedAt() { return createdAt; }
    public void setCreatedAt(Instant createdAt) { this.createdAt = createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(Instant updatedAt) { this.updatedAt = updatedAt; }
    public Instant getResolvedAt() { return resolvedAt; }
    public void setResolvedAt(Instant resolvedAt) { this.resolvedAt = resolvedAt; }
    public Instant getLastNotifiedAt() { return lastNotifiedAt; }
    public void setLastNotifiedAt(Instant lastNotifiedAt) { this.lastNotifiedAt = lastNotifiedAt; }
}
