package com.yowyob.geofence.application.service;

import com.yowyob.geofence.config.ObjectImageProperties;
import com.yowyob.geofence.domain.exception.ImageLimitExceededException;
import com.yowyob.geofence.domain.exception.ImageTooLargeException;
import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.ObjectImageNotFoundException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.exception.UnsupportedImageTypeException;
import com.yowyob.geofence.domain.model.ObjectImage;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.StoredFile;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase;
import com.yowyob.geofence.domain.port.out.FileStoragePort;
import com.yowyob.geofence.domain.port.out.ObjectImagePersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Application service for managing the images of a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class ObjectImageService implements ManageObjectImagesUseCase {

    private final PlatformObjectPersistencePort object_persistence_port;
    private final ObjectImagePersistencePort image_persistence_port;
    private final FileStoragePort file_storage_port;
    private final ObjectImageProperties properties;

    public ObjectImageService(
            PlatformObjectPersistencePort object_persistence_port,
            ObjectImagePersistencePort image_persistence_port,
            FileStoragePort file_storage_port,
            ObjectImageProperties properties
    ) {
        this.object_persistence_port = object_persistence_port;
        this.image_persistence_port = image_persistence_port;
        this.file_storage_port = file_storage_port;
        this.properties = properties;
    }

    @Override
    @Transactional
    public ObjectImage addImage(UUID platformId, UUID objectId, ImageUpload upload) {
        PlatformObject object = requireObjectOnPlatform(platformId, objectId);
        if (!object.isActive()) {
            throw new InactivePlatformObjectException("Cannot add images to an inactive object: " + objectId);
        }
        validateContentType(upload.contentType());
        validateSize(upload.sizeBytes(), upload.content());

        long current = image_persistence_port.countByObjectId(objectId);
        if (current >= properties.getMaxImagesPerObject()) {
            throw new ImageLimitExceededException(
                    "Image limit reached for object (Limit: " + properties.getMaxImagesPerObject() + ")"
            );
        }

        UUID imageId = UUID.randomUUID();
        StoredFile stored = file_storage_port.store(objectId, imageId, upload.contentType(), upload.content());
        try {
            int position = image_persistence_port.maxPositionByObjectId(objectId) + 1;
            ObjectImage image = ObjectImage.create(
                    imageId,
                    objectId,
                    safeFileName(upload.fileName(), imageId),
                    stored.storagePath(),
                    stored.url(),
                    upload.contentType(),
                    stored.sizeBytes(),
                    position
            );
            return image_persistence_port.save(image);
        } catch (RuntimeException e) {
            // Compensate: the binary was written but metadata persistence failed.
            file_storage_port.delete(stored.storagePath());
            throw e;
        }
    }

    @Override
    public List<ObjectImage> listImages(UUID platformId, UUID objectId) {
        requireObjectOnPlatform(platformId, objectId);
        return image_persistence_port.findAllByObjectId(objectId);
    }

    @Override
    public ObjectImage getImage(UUID platformId, UUID objectId, UUID imageId) {
        requireObjectOnPlatform(platformId, objectId);
        return requireImageOnObject(objectId, imageId);
    }

    @Override
    @Transactional
    public void deleteImage(UUID platformId, UUID objectId, UUID imageId) {
        requireObjectOnPlatform(platformId, objectId);
        ObjectImage image = requireImageOnObject(objectId, imageId);
        image_persistence_port.deleteById(imageId);
        file_storage_port.delete(image.storagePath());
    }

    @Override
    @Transactional
    public void deleteAllImages(UUID objectId) {
        image_persistence_port.deleteAllByObjectId(objectId);
        file_storage_port.deleteObjectDirectory(objectId);
    }

    private PlatformObject requireObjectOnPlatform(UUID platformId, UUID objectId) {
        PlatformObject object = object_persistence_port.findById(objectId)
                .orElseThrow(() -> new PlatformObjectNotFoundException("Object not found: " + objectId));
        if (!object.platform_id().equals(platformId)) {
            throw new PlatformObjectNotFoundException(
                    "Object " + objectId + " does not belong to platform " + platformId
            );
        }
        return object;
    }

    private ObjectImage requireImageOnObject(UUID objectId, UUID imageId) {
        ObjectImage image = image_persistence_port.findById(imageId)
                .orElseThrow(() -> new ObjectImageNotFoundException("Image not found: " + imageId));
        if (!image.objectId().equals(objectId)) {
            throw new ObjectImageNotFoundException(
                    "Image " + imageId + " does not belong to object " + objectId
            );
        }
        return image;
    }

    private void validateContentType(String contentType) {
        if (contentType == null || contentType.isBlank()) {
            throw new UnsupportedImageTypeException("Missing content type; an image file is required");
        }
        String normalized = contentType.toLowerCase(Locale.ROOT).trim();
        List<String> allowed = properties.getAllowedContentTypes();
        if (allowed != null && !allowed.isEmpty()) {
            boolean ok = allowed.stream().anyMatch(a -> a.equalsIgnoreCase(normalized));
            if (!ok) {
                throw new UnsupportedImageTypeException("Unsupported image type: " + contentType);
            }
            return;
        }
        if (!normalized.startsWith("image/")) {
            throw new UnsupportedImageTypeException("Only image/* content types are accepted; got: " + contentType);
        }
    }

    private void validateSize(long declaredSize, byte[] content) {
        long actual = content == null ? 0 : content.length;
        if (actual <= 0) {
            throw new IllegalArgumentException("Uploaded image is empty");
        }
        if (actual > properties.getMaxFileSizeBytes()) {
            throw new ImageTooLargeException(
                    "Image exceeds the maximum allowed size of " + properties.getMaxFileSizeBytes() + " bytes"
            );
        }
    }

    private String safeFileName(String fileName, UUID imageId) {
        if (fileName == null || fileName.isBlank()) {
            return imageId.toString();
        }
        String base = fileName.replace("\\", "/");
        int slash = base.lastIndexOf('/');
        if (slash >= 0) {
            base = base.substring(slash + 1);
        }
        base = base.trim();
        return base.isEmpty() ? imageId.toString() : base;
    }
}
