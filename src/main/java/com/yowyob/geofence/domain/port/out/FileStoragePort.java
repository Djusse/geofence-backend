package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.StoredFile;

import java.util.UUID;

/**
 * Output port for binary file storage. The default adapter writes to a local folder;
 * it can be swapped for an object store (S3/MinIO) without touching the domain.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface FileStoragePort {

    /** Writes the binary and returns its relative path and public URL. */
    StoredFile store(UUID objectId, UUID imageId, String contentType, byte[] content);

    /** Deletes a stored file; idempotent (does not fail if missing). */
    void delete(String storagePath);

    /** Deletes the whole directory of an object's images. */
    void deleteObjectDirectory(UUID objectId);
}
