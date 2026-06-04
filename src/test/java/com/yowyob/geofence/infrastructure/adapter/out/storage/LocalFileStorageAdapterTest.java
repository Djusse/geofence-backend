package com.yowyob.geofence.infrastructure.adapter.out.storage;

import com.yowyob.geofence.config.ObjectImageProperties;
import com.yowyob.geofence.domain.model.StoredFile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Tests for {@link LocalFileStorageAdapter}.
 */
class LocalFileStorageAdapterTest {

    private LocalFileStorageAdapter adapterFor(Path root, String baseUrl) {
        ObjectImageProperties props = new ObjectImageProperties();
        props.setStorageRoot(root.toString());
        props.setUrlPathPrefix("/media/object-images");
        props.setPublicBaseUrl(baseUrl);
        return new LocalFileStorageAdapter(props);
    }

    @Test
    void shouldStoreFileAndBuildRelativeUrl(@TempDir Path root) {
        LocalFileStorageAdapter adapter = adapterFor(root, "");
        UUID objectId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();

        StoredFile stored = adapter.store(objectId, imageId, "image/png", new byte[]{1, 2, 3});

        assertThat(stored.sizeBytes()).isEqualTo(3);
        assertThat(stored.storagePath()).isEqualTo(objectId + "/" + imageId + ".png");
        assertThat(stored.url()).isEqualTo("/media/object-images/" + objectId + "/" + imageId + ".png");
        assertThat(Files.exists(root.resolve(stored.storagePath()))).isTrue();
    }

    @Test
    void shouldBuildAbsoluteUrlWhenBaseConfigured(@TempDir Path root) {
        LocalFileStorageAdapter adapter = adapterFor(root, "http://localhost:8080/");
        UUID objectId = UUID.randomUUID();
        UUID imageId = UUID.randomUUID();

        StoredFile stored = adapter.store(objectId, imageId, "image/jpeg", new byte[]{1});

        assertThat(stored.url()).startsWith("http://localhost:8080/media/object-images/");
        assertThat(stored.url()).endsWith(imageId + ".jpg");
    }

    @Test
    void shouldDeriveExtensionFromUnknownImageSubtype(@TempDir Path root) {
        LocalFileStorageAdapter adapter = adapterFor(root, "");
        StoredFile stored = adapter.store(UUID.randomUUID(), UUID.randomUUID(), "image/svg+xml", new byte[]{1});
        assertThat(stored.storagePath()).endsWith(".svg");
    }

    @Test
    void shouldDeleteFile(@TempDir Path root) {
        LocalFileStorageAdapter adapter = adapterFor(root, "");
        UUID objectId = UUID.randomUUID();
        StoredFile stored = adapter.store(objectId, UUID.randomUUID(), "image/png", new byte[]{1});
        assertThat(Files.exists(root.resolve(stored.storagePath()))).isTrue();

        adapter.delete(stored.storagePath());

        assertThat(Files.exists(root.resolve(stored.storagePath()))).isFalse();
    }

    @Test
    void shouldDeleteEntireObjectDirectory(@TempDir Path root) {
        LocalFileStorageAdapter adapter = adapterFor(root, "");
        UUID objectId = UUID.randomUUID();
        adapter.store(objectId, UUID.randomUUID(), "image/png", new byte[]{1});
        adapter.store(objectId, UUID.randomUUID(), "image/png", new byte[]{2});

        adapter.deleteObjectDirectory(objectId);

        assertThat(Files.exists(root.resolve(objectId.toString()))).isFalse();
    }

    @Test
    void shouldNotFailWhenDeletingMissingFile(@TempDir Path root) {
        LocalFileStorageAdapter adapter = adapterFor(root, "");
        adapter.delete("does/not/exist.png");
        adapter.delete(null);
        adapter.deleteObjectDirectory(UUID.randomUUID());
    }
}
