package com.yowyob.geofence.domain.model;

/**
 * Result of writing a binary to file storage: the path relative to the storage root
 * and the public URL through which it can be read.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public record StoredFile(String storagePath, String url, long sizeBytes) {
}
