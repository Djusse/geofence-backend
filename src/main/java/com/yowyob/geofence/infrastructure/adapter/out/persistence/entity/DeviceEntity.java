package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity representing a device.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@Table(name = "devices")
public class DeviceEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "object_id", nullable = false)
    private UUID objectId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "api_key")
    private String apiKey;

    /** Kind of device (`mobile_app` / `hardware_sensor`), see V21 migration. */
    @Column(name = "device_type", nullable = false)
    private String deviceType = "mobile_app";

    /** Interval between two batches in seconds, see V22 migration (L6). */
    @Column(name = "transmission_interval_seconds", nullable = false)
    private int transmissionIntervalSeconds = 30;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    public DeviceEntity() {
    }

    /**
     * Legacy-friendly constructor: an entity built without an explicit kind is a
     * {@code mobile_app} device (same default as the V21 column default).
     */
    public DeviceEntity(
            UUID id,
            UUID objectId,
            String name,
            String apiKey,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(id, objectId, name, apiKey, "mobile_app", active, createdAt, updatedAt);
    }

    public DeviceEntity(
            UUID id,
            UUID objectId,
            String name,
            String apiKey,
            String deviceType,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(id, objectId, name, apiKey, deviceType, 30, active, createdAt, updatedAt);
    }

    public DeviceEntity(
            UUID id,
            UUID objectId,
            String name,
            String apiKey,
            String deviceType,
            int transmissionIntervalSeconds,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.objectId = objectId;
        this.name = name;
        this.apiKey = apiKey;
        this.deviceType = deviceType == null ? "mobile_app" : deviceType;
        this.transmissionIntervalSeconds = transmissionIntervalSeconds;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getObjectId() {
        return objectId;
    }

    public void setObjectId(UUID objectId) {
        this.objectId = objectId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getApiKey() {
        return apiKey;
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    public String getDeviceType() {
        return deviceType;
    }

    public void setDeviceType(String deviceType) {
        this.deviceType = deviceType;
    }

    public int getTransmissionIntervalSeconds() {
        return transmissionIntervalSeconds;
    }

    public void setTransmissionIntervalSeconds(int transmissionIntervalSeconds) {
        this.transmissionIntervalSeconds = transmissionIntervalSeconds;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(Instant updatedAt) {
        this.updatedAt = updatedAt;
    }
}
