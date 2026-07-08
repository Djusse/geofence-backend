package com.yowyob.geofence.infrastructure.adapter.out.storage;

import com.yowyob.geofence.config.ObjectImageProperties;
import com.yowyob.geofence.domain.model.StoredFile;
import com.yowyob.geofence.domain.port.out.FileStoragePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Comparator;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import org.springframework.beans.factory.annotation.Qualifier;

/**
 * Stores object image binaries on the local filesystem under a per-object directory.
 * Files are exposed through the static resource handler configured in
 * {@code MediaResourceConfig}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Qualifier("localFileStorageAdapter")
@Component
public class LocalFileStorageAdapter implements FileStoragePort {

    private static final Logger log = LoggerFactory.getLogger(LocalFileStorageAdapter.class);

    private static final Map<String, String> EXTENSION_BY_TYPE = Map.of(
            "image/jpeg", "jpg",
            "image/jpg", "jpg",
            "image/png", "png",
            "image/gif", "gif",
            "image/webp", "webp",
            "image/bmp", "bmp",
            "image/tiff", "tiff",
            "image/svg+xml", "svg",
            "image/x-icon", "ico"
    );

    private final Path root;
    private final String urlPathPrefix;
    private final String publicBaseUrl;

    public LocalFileStorageAdapter(ObjectImageProperties properties) {
        this.root = Paths.get(properties.getStorageRoot()).toAbsolutePath().normalize();
        String prefix = properties.getUrlPathPrefix();
        this.urlPathPrefix = prefix.endsWith("/") ? prefix.substring(0, prefix.length() - 1) : prefix;
        String base = properties.getPublicBaseUrl();
        this.publicBaseUrl = (base == null || base.isBlank())
                ? ""
                : (base.endsWith("/") ? base.substring(0, base.length() - 1) : base);
        try {
            Files.createDirectories(root);
        } catch (IOException e) {
            throw new UncheckedIOException("Cannot create image storage root: " + root, e);
        }
    }

    @Override
    public StoredFile store(UUID objectId, UUID imageId, String contentType, byte[] content) {
        String extension = extensionFor(contentType);
        String relativeName = imageId + (extension.isEmpty() ? "" : "." + extension);
        Path objectDir = root.resolve(objectId.toString()).normalize();
        Path target = objectDir.resolve(relativeName).normalize();
        if (!target.startsWith(root)) {
            throw new IllegalArgumentException("Resolved storage path escapes the storage root");
        }
        try {
            Files.createDirectories(objectDir);
            Files.write(target, content);
        } catch (IOException e) {
            throw new UncheckedIOException("Failed to write image file: " + target, e);
        }
        String storagePath = objectId + "/" + relativeName;
        String url = publicBaseUrl + urlPathPrefix + "/" + storagePath;
        return new StoredFile(storagePath, url, content.length);
    }

    @Override
    public void delete(String storagePath) {
        if (storagePath == null || storagePath.isBlank()) {
            return;
        }
        Path target = root.resolve(storagePath).normalize();
        if (!target.startsWith(root)) {
            log.warn("Refusing to delete path outside storage root: {}", storagePath);
            return;
        }
        try {
            Files.deleteIfExists(target);
        } catch (IOException e) {
            log.warn("Failed to delete image file {}: {}", target, e.getMessage());
        }
    }

    @Override
    public void deleteObjectDirectory(UUID objectId) {
        Path objectDir = root.resolve(objectId.toString()).normalize();
        if (!objectDir.startsWith(root) || !Files.exists(objectDir)) {
            return;
        }
        try (Stream<Path> paths = Files.walk(objectDir)) {
            paths.sorted(Comparator.reverseOrder()).forEach(p -> {
                try {
                    Files.deleteIfExists(p);
                } catch (IOException e) {
                    log.warn("Failed to delete {}: {}", p, e.getMessage());
                }
            });
        } catch (IOException e) {
            log.warn("Failed to delete object image directory {}: {}", objectDir, e.getMessage());
        }
    }

    private String extensionFor(String contentType) {
        if (contentType == null) {
            return "";
        }
        String normalized = contentType.toLowerCase();
        int semicolon = normalized.indexOf(';');
        if (semicolon >= 0) {
            normalized = normalized.substring(0, semicolon).trim();
        }
        String known = EXTENSION_BY_TYPE.get(normalized);
        if (known != null) {
            return known;
        }
        if (normalized.startsWith("image/")) {
            String subtype = normalized.substring("image/".length());
            int plus = subtype.indexOf('+');
            if (plus >= 0) {
                subtype = subtype.substring(0, plus);
            }
            String cleaned = subtype.replaceAll("[^a-z0-9]", "");
            return cleaned.isEmpty() ? "" : cleaned;
        }
        return "";
    }
}
