package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.StoredFile;

import java.util.UUID;

/**
 * Outgoing port for uploading and retrieving files via the Kernel's centralized
 * file storage ({@code /api/files}).
 *
 * <p>By delegating to the Kernel, binary assets are deduplicated across all
 * Yowyob applications and served through a uniform CDN-backed URL scheme.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public interface KernelFileStoragePort {

    /**
     * Uploads a raw binary file to the Kernel and returns a {@link StoredFile}
     * descriptor that can be persisted locally by Yowfencer.
     *
     * @param objectId    the Yowfencer object that owns this file (used for path prefixing)
     * @param imageId     the local identifier that will become the Kernel {@code fileName}
     * @param contentType MIME type of the payload (e.g., {@code image/png})
     * @param content     the raw byte array of the file
     * @param userToken   a Bearer token forwarded to the Kernel; may be {@code null}
     *                    for internal uploads using a service credential
     * @return a {@link StoredFile} with the Kernel-assigned URL and path
     */
    StoredFile upload(UUID objectId, UUID imageId, String contentType, byte[] content, String userToken);

    /**
     * Instructs the Kernel to delete a previously uploaded file.
     *
     * @param kernelFileId the Kernel-issued file identifier
     * @param userToken    a Bearer token to authorize the deletion; may be {@code null}
     */
    void delete(String kernelFileId, String userToken);
}
