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
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase.ImageUpload;
import com.yowyob.geofence.domain.port.out.FileStoragePort;
import com.yowyob.geofence.domain.port.out.ObjectImagePersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Exhaustive unit tests for {@link ObjectImageService}.
 */
class ObjectImageServiceTest {

    private PlatformObjectPersistencePort object_persistence;
    private ObjectImagePersistencePort image_persistence;
    private FileStoragePort file_storage;
    private ObjectImageProperties properties;
    private ObjectImageService service;

    private UUID platform_id;
    private UUID object_id;
    private PlatformObject active_object;

    @BeforeEach
    void setUp() {
        object_persistence = mock(PlatformObjectPersistencePort.class);
        image_persistence = mock(ObjectImagePersistencePort.class);
        file_storage = mock(FileStoragePort.class);
        properties = new ObjectImageProperties();
        properties.setMaxImagesPerObject(10);
        properties.setMaxFileSizeBytes(10L * 1024 * 1024);
        service = new ObjectImageService(object_persistence, image_persistence, file_storage, properties);

        platform_id = UUID.randomUUID();
        object_id = UUID.randomUUID();
        active_object = new PlatformObject(
                object_id, platform_id, "Truck", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
    }

    private ImageUpload upload(String type, byte[] content) {
        return new ImageUpload("photo.png", type, content == null ? 0 : content.length, content);
    }

    @Test
    void shouldAddImageSuccessfully() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(image_persistence.countByObjectId(object_id)).thenReturn(0L);
        when(image_persistence.maxPositionByObjectId(object_id)).thenReturn(-1);
        when(file_storage.store(eq(object_id), any(), eq("image/png"), any()))
                .thenReturn(new StoredFile(object_id + "/x.png", "/media/object-images/" + object_id + "/x.png", 4));
        when(image_persistence.save(any(ObjectImage.class))).thenAnswer(inv -> inv.getArgument(0));

        ObjectImage result = service.addImage(platform_id, object_id, upload("image/png", new byte[]{1, 2, 3, 4}));

        assertThat(result.objectId()).isEqualTo(object_id);
        assertThat(result.contentType()).isEqualTo("image/png");
        assertThat(result.position()).isEqualTo(0);
        verify(image_persistence).save(any(ObjectImage.class));
    }

    @Test
    void shouldAssignNextPosition() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(image_persistence.countByObjectId(object_id)).thenReturn(3L);
        when(image_persistence.maxPositionByObjectId(object_id)).thenReturn(2);
        when(file_storage.store(any(), any(), any(), any()))
                .thenReturn(new StoredFile("p", "u", 4));
        when(image_persistence.save(any(ObjectImage.class))).thenAnswer(inv -> inv.getArgument(0));

        ObjectImage result = service.addImage(platform_id, object_id, upload("image/jpeg", new byte[]{1, 2, 3, 4}));

        assertThat(result.position()).isEqualTo(3);
    }

    @Test
    void shouldThrowWhenObjectNotFound() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("image/png", new byte[]{1})))
                .isInstanceOf(PlatformObjectNotFoundException.class);
        verify(file_storage, never()).store(any(), any(), any(), any());
    }

    @Test
    void shouldThrowWhenObjectBelongsToAnotherPlatform() {
        PlatformObject other = new PlatformObject(
                object_id, UUID.randomUUID(), "X", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("image/png", new byte[]{1})))
                .isInstanceOf(PlatformObjectNotFoundException.class)
                .hasMessageContaining("does not belong to platform");
    }

    @Test
    void shouldThrowWhenObjectInactive() {
        PlatformObject inactive = new PlatformObject(
                object_id, platform_id, "X", UUID.randomUUID(), false, Instant.now(), Instant.now()
        );
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("image/png", new byte[]{1})))
                .isInstanceOf(InactivePlatformObjectException.class);
    }

    @Test
    void shouldThrowWhenContentTypeNotImage() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("application/pdf", new byte[]{1})))
                .isInstanceOf(UnsupportedImageTypeException.class);
    }

    @Test
    void shouldThrowWhenContentTypeMissing() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload(null, new byte[]{1})))
                .isInstanceOf(UnsupportedImageTypeException.class);
    }

    @Test
    void shouldRespectExplicitAllowedContentTypes() {
        properties.setAllowedContentTypes(List.of("image/png"));
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("image/gif", new byte[]{1})))
                .isInstanceOf(UnsupportedImageTypeException.class);
    }

    @Test
    void shouldThrowWhenImageEmpty() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("image/png", new byte[]{})))
                .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldThrowWhenImageTooLarge() {
        properties.setMaxFileSizeBytes(2);
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("image/png", new byte[]{1, 2, 3})))
                .isInstanceOf(ImageTooLargeException.class);
    }

    @Test
    void shouldThrowWhenLimitReached() {
        properties.setMaxImagesPerObject(2);
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(image_persistence.countByObjectId(object_id)).thenReturn(2L);

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("image/png", new byte[]{1, 2})))
                .isInstanceOf(ImageLimitExceededException.class);
        verify(file_storage, never()).store(any(), any(), any(), any());
    }

    @Test
    void shouldCompensateWhenPersistenceFails() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(image_persistence.countByObjectId(object_id)).thenReturn(0L);
        when(image_persistence.maxPositionByObjectId(object_id)).thenReturn(-1);
        when(file_storage.store(any(), any(), any(), any()))
                .thenReturn(new StoredFile("obj/x.png", "u", 4));
        when(image_persistence.save(any(ObjectImage.class))).thenThrow(new RuntimeException("db down"));

        assertThatThrownBy(() -> service.addImage(platform_id, object_id, upload("image/png", new byte[]{1, 2, 3, 4})))
                .isInstanceOf(RuntimeException.class);
        verify(file_storage).delete("obj/x.png");
    }

    @Test
    void shouldListImages() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        ObjectImage img = ObjectImage.create(UUID.randomUUID(), object_id, "a.png", "p", "u", "image/png", 4, 0);
        when(image_persistence.findAllByObjectId(object_id)).thenReturn(List.of(img));

        assertThat(service.listImages(platform_id, object_id)).hasSize(1);
    }

    @Test
    void shouldGetImage() {
        UUID image_id = UUID.randomUUID();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        ObjectImage img = ObjectImage.create(image_id, object_id, "a.png", "p", "u", "image/png", 4, 0);
        when(image_persistence.findById(image_id)).thenReturn(Optional.of(img));

        assertThat(service.getImage(platform_id, object_id, image_id).id()).isEqualTo(image_id);
    }

    @Test
    void shouldThrowWhenImageNotFound() {
        UUID image_id = UUID.randomUUID();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(image_persistence.findById(image_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getImage(platform_id, object_id, image_id))
                .isInstanceOf(ObjectImageNotFoundException.class);
    }

    @Test
    void shouldThrowWhenImageBelongsToAnotherObject() {
        UUID image_id = UUID.randomUUID();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        ObjectImage img = ObjectImage.create(image_id, UUID.randomUUID(), "a.png", "p", "u", "image/png", 4, 0);
        when(image_persistence.findById(image_id)).thenReturn(Optional.of(img));

        assertThatThrownBy(() -> service.getImage(platform_id, object_id, image_id))
                .isInstanceOf(ObjectImageNotFoundException.class)
                .hasMessageContaining("does not belong to object");
    }

    @Test
    void shouldDeleteImageAndRemoveFile() {
        UUID image_id = UUID.randomUUID();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        ObjectImage img = ObjectImage.create(image_id, object_id, "a.png", "obj/a.png", "u", "image/png", 4, 0);
        when(image_persistence.findById(image_id)).thenReturn(Optional.of(img));

        service.deleteImage(platform_id, object_id, image_id);

        verify(image_persistence).deleteById(image_id);
        verify(file_storage).delete("obj/a.png");
    }

    @Test
    void shouldDeleteAllImages() {
        service.deleteAllImages(object_id);

        verify(image_persistence).deleteAllByObjectId(object_id);
        verify(file_storage).deleteObjectDirectory(object_id);
    }
}
