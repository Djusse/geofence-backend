package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;

import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity representing a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@Table(
        name = "platform_objects",
        uniqueConstraints = @UniqueConstraint(columnNames = {"platform_id", "external_identifier"})
)
public class PlatformObjectEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "platform_id", nullable = false)
    private UUID platformId;

    @Column(name = "name", nullable = false)
    private String name;

    @Column(name = "external_identifier", nullable = false)
    private UUID externalIdentifier;

    @Column(name = "description")
    private String description;

    @Column(name = "object_type")
    private String objectType;

    @Column(name = "active", nullable = false)
    private boolean active;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @Column(name = "external_user_id")
    private String externalUserId;

    public PlatformObjectEntity() {
    }

    public PlatformObjectEntity(
            UUID id,
            UUID platformId,
            String name,
            UUID externalIdentifier,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        this(id, platformId, name, externalIdentifier, active, createdAt, updatedAt, null, null, null);
    }

    public PlatformObjectEntity(
            UUID id,
            UUID platformId,
            String name,
            UUID externalIdentifier,
            boolean active,
            Instant createdAt,
            Instant updatedAt,
            String description,
            String objectType
    ) {
        this(id, platformId, name, externalIdentifier, active, createdAt, updatedAt, description, objectType, null);
    }

    public PlatformObjectEntity(
            UUID id,
            UUID platformId,
            String name,
            UUID externalIdentifier,
            boolean active,
            Instant createdAt,
            Instant updatedAt,
            String description,
            String objectType,
            String externalUserId
    ) {
        this.id = id;
        this.platformId = platformId;
        this.name = name;
        this.externalIdentifier = externalIdentifier;
        this.description = description;
        this.objectType = objectType;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.externalUserId = externalUserId;
    }

    public String getExternalUserId() {
        return externalUserId;
    }

    public void setExternalUserId(String externalUserId) {
        this.externalUserId = externalUserId;
    }

    public UUID getId() {
        return id;
    }

    public void setId(UUID id) {
        this.id = id;
    }

    public UUID getPlatformId() {
        return platformId;
    }

    public void setPlatformId(UUID platformId) {
        this.platformId = platformId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public UUID getExternalIdentifier() {
        return externalIdentifier;
    }

    public void setExternalIdentifier(UUID externalIdentifier) {
        this.externalIdentifier = externalIdentifier;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public String getObjectType() {
        return objectType;
    }

    public void setObjectType(String objectType) {
        this.objectType = objectType;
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
