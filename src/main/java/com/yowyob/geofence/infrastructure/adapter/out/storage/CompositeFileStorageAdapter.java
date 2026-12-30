package com.yowyob.geofence.infrastructure.adapter.out.storage;

import com.yowyob.geofence.domain.model.StoredFile;
import com.yowyob.geofence.domain.port.out.FileStoragePort;
import com.yowyob.geofence.domain.port.out.KernelFileStoragePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * A composite {@link FileStoragePort} that first attempts to delegate file operations
 * to the Kernel ({@code /api/files}) and automatically falls back to the local
 * {@link LocalFileStorageAdapter} when the Kernel is unavailable.
 *
 * <p>This ensures continuous availability of the image upload feature regardless of
 * Kernel connectivity while progressively migrating assets to the centralised store.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Primary
@Component
public class CompositeFileStorageAdapter implements FileStoragePort {

    private static final Logger log = LoggerFactory.getLogger(CompositeFileStorageAdapter.class);

    private final KernelFileStoragePort kernel_storage;
    private final LocalFileStorageAdapter local_storage;

    public CompositeFileStorageAdapter(
            KernelFileStoragePort kernel_storage,
            @Qualifier("localFileStorageAdapter") LocalFileStorageAdapter local_storage
    ) {
        this.kernel_storage = kernel_storage;
        this.local_storage = local_storage;
    }

    /**
     * Stores the file content. Tries the Kernel first; falls back to local storage
     * transparently if the Kernel upload fails.
     *
     * @param objectId    the owning Yowfencer object identifier
     * @param imageId     the local image identifier used as filename
     * @param contentType MIME type of the content
     * @param content     raw bytes of the file
     * @return a {@link StoredFile} descriptor (Kernel or local URL depending on outcome)
     */
    @Override
    public StoredFile store(UUID objectId, UUID imageId, String contentType, byte[] content) {
        try {
            StoredFile stored = kernel_storage.upload(objectId, imageId, contentType, content, null);
            log.debug("File {} uploaded to Kernel (fileId={})", imageId, stored.storagePath());
            return stored;
        } catch (Exception e) {
            log.warn("Kernel file upload failed, falling back to local storage. Cause: {}", e.getMessage());
            return local_storage.store(objectId, imageId, contentType, content);
        }
    }

    /**
     * Deletes a stored file. Determines whether the path refers to a Kernel file ID
     * (UUID format) or a local filesystem path and routes the deletion accordingly.
     *
     * @param storagePath either the Kernel fileId (UUID) or the local relative path
     */
    @Override
    public void delete(String storagePath) {
        if (isKernelFileId(storagePath)) {
            try {
                kernel_storage.delete(storagePath, null);
                log.debug("File {} deleted from Kernel.", storagePath);
            } catch (Exception e) {
                log.warn("Kernel file delete failed for path={}. Cause: {}", storagePath, e.getMessage());
            }
        } else {
            local_storage.delete(storagePath);
        }
    }

    @Override
    public void deleteObjectDirectory(UUID objectId) {
        // Local storage manages directory structure; Kernel files are deleted individually.
        try {
            local_storage.deleteObjectDirectory(objectId);
        } catch (Exception e) {
            log.warn("Could not delete local object directory for objectId={}. Cause: {}", objectId, e.getMessage());
        }
    }

    /**
     * Heuristic: if the storagePath is a valid UUID string it was stored in the Kernel;
     * otherwise it is a local filesystem relative path.
     */
    private static boolean isKernelFileId(String path) {
        if (path == null) return false;
        try {
            UUID.fromString(path);
            return true;
        } catch (IllegalArgumentException e) {
            return false;
        }
    }
}
