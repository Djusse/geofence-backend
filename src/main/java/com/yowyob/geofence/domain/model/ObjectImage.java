package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * An image attached to a {@link PlatformObject}. The binary lives on the API's file
 * storage; this descriptor keeps the metadata and the public URL.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public final class ObjectImage {

    private final UUID id;
    private final UUID objectId;
    private final String fileName;
    private final String storagePath;
    private final String url;
    private final String contentType;
    private final long sizeBytes;
    private final int position;
    private final Instant createdAt;

    public ObjectImage(
            UUID id,
            UUID objectId,
            String fileName,
            String storagePath,
            String url,
            String contentType,
            long sizeBytes,
            int position,
            Instant createdAt
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Image ID cannot be null");
        }
        if (objectId == null) {
            throw new IllegalArgumentException("Object ID cannot be null");
        }
        if (fileName == null || fileName.isBlank()) {
            throw new IllegalArgumentException("File name cannot be blank");
        }
        if (storagePath == null || storagePath.isBlank()) {
            throw new IllegalArgumentException("Storage path cannot be blank");
        }
        if (url == null || url.isBlank()) {
            throw new IllegalArgumentException("URL cannot be blank");
        }
        if (contentType == null || contentType.isBlank()) {
            throw new IllegalArgumentException("Content type cannot be blank");
        }
        if (sizeBytes <= 0) {
            throw new IllegalArgumentException("Size must be strictly positive");
        }
        this.id = id;
        this.objectId = objectId;
        this.fileName = fileName;
        this.storagePath = storagePath;
        this.url = url;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.position = position;
        this.createdAt = createdAt;
    }

    public static ObjectImage create(
            UUID id,
            UUID objectId,
            String fileName,
            String storagePath,
            String url,
            String contentType,
            long sizeBytes,
            int position
    ) {
        return new ObjectImage(id, objectId, fileName, storagePath, url, contentType, sizeBytes, position, Instant.now());
    }

    public UUID id() { return id; }
    public UUID objectId() { return objectId; }
    public String fileName() { return fileName; }
    public String storagePath() { return storagePath; }
    public String url() { return url; }
    public String contentType() { return contentType; }
    public long sizeBytes() { return sizeBytes; }
    public int position() { return position; }
    public Instant createdAt() { return createdAt; }
}
