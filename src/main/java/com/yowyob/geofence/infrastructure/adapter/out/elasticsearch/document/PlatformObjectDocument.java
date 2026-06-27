package com.yowyob.geofence.infrastructure.adapter.out.elasticsearch.document;

import org.springframework.data.annotation.Id;
import org.springframework.data.elasticsearch.annotations.Document;
import org.springframework.data.elasticsearch.annotations.Field;
import org.springframework.data.elasticsearch.annotations.FieldType;
import org.springframework.data.elasticsearch.annotations.Setting;

import java.time.Instant;
import java.util.UUID;

/**
 * Elasticsearch document mapping for a tracked platform object.
 *
 * <p>Stored in the {@code geofence-objects} index. Supports full-text search
 * on {@code name} and {@code description}, and exact filtering on
 * {@code platformId}, {@code objectType}, and {@code active}.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Document(indexName = "geofence-objects")
@Setting(shards = 1, replicas = 0)   // Single-node development setting
public class PlatformObjectDocument {

    @Id
    private String id;

    @Field(type = FieldType.Keyword)
    private String platformId;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String name;

    @Field(type = FieldType.Text, analyzer = "standard")
    private String description;

    @Field(type = FieldType.Keyword)
    private String objectType;

    @Field(type = FieldType.Keyword)
    private String externalUserId;

    @Field(type = FieldType.Boolean)
    private boolean active;

    @Field(type = FieldType.Date)
    private Instant createdAt;

    @Field(type = FieldType.Date)
    private Instant updatedAt;

    // ─── Constructors ─────────────────────────────────────────────────────────

    public PlatformObjectDocument() {}

    public PlatformObjectDocument(
            String id,
            String platformId,
            String name,
            String description,
            String objectType,
            String externalUserId,
            boolean active,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.platformId = platformId;
        this.name = name;
        this.description = description;
        this.objectType = objectType;
        this.externalUserId = externalUserId;
        this.active = active;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    // ─── Factory from domain ──────────────────────────────────────────────────

    public static PlatformObjectDocument fromDomain(
            com.yowyob.geofence.domain.model.PlatformObject obj
    ) {
        return new PlatformObjectDocument(
                obj.id().toString(),
                obj.platform_id().toString(),
                obj.name(),
                obj.description(),
                obj.objectType(),
                obj.external_user_id(),
                obj.isActive(),
                obj.created_at(),
                obj.updated_at()
        );
    }

    // ─── Getters ──────────────────────────────────────────────────────────────

    public String getId() { return id; }
    public String getPlatformId() { return platformId; }
    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getObjectType() { return objectType; }
    public String getExternalUserId() { return externalUserId; }
    public boolean isActive() { return active; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
}
