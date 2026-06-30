package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.ObjectImage;

import java.util.List;
import java.util.UUID;

/**
 * Input port for managing the images of a platform object (0..N images).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public interface ManageObjectImagesUseCase {

    /** Transport-neutral upload payload (no WebFlux types leak into the domain). */
    record ImageUpload(String fileName, String contentType, long sizeBytes, byte[] content) {}

    ObjectImage addImage(UUID platformId, UUID objectId, ImageUpload upload);

    List<ObjectImage> listImages(UUID platformId, UUID objectId);

    ObjectImage getImage(UUID platformId, UUID objectId, UUID imageId);

    void deleteImage(UUID platformId, UUID objectId, UUID imageId);

    /** Purges all images (files + metadata) of an object; used when the object is deleted. */
    void deleteAllImages(UUID objectId);
}
