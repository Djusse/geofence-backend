package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.ObjectImage;

import java.time.Instant;
import java.util.UUID;

/**
 * Response payload for an object image.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record ObjectImageResponse(
        @JsonProperty("id")
        UUID id,

        @JsonProperty("object_id")
        UUID objectId,

        @JsonProperty("file_name")
        String fileName,

        @JsonProperty("url")
        String url,

        @JsonProperty("content_type")
        String contentType,

        @JsonProperty("size_bytes")
        long sizeBytes,

        @JsonProperty("position")
        int position,

        @JsonProperty("created_at")
        Instant createdAt
) {
    public static ObjectImageResponse fromDomain(ObjectImage image) {
        return new ObjectImageResponse(
                image.id(),
                image.objectId(),
                image.fileName(),
                image.url(),
                image.contentType(),
                image.sizeBytes(),
                image.position(),
                image.createdAt()
        );
    }
}
