package com.yowyob.geofence.config;

import jakarta.validation.constraints.Min;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

import java.util.List;

/**
 * Configuration of object image storage and limits.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Validated
@ConfigurationProperties(prefix = "geofence.images")
public class ObjectImageProperties {

    /** Filesystem root where image binaries are written. */
    private String storage_root = "./data/object-images";

    /** URL path under which stored images are served by the static handler. */
    private String url_path_prefix = "/media/object-images";

    /** Absolute base URL used to build public links (e.g. http://localhost:8080). Empty = relative URLs. */
    private String public_base_url = "";

    @Min(1)
    private int max_images_per_object = 10;

    @Min(1)
    private long max_file_size_bytes = 10L * 1024 * 1024;

    /** Allowed content types. Empty list = accept any {@code image/*} type. */
    private List<String> allowed_content_types = List.of();

    public String getStorageRoot() { return storage_root; }
    public void setStorageRoot(String storage_root) { this.storage_root = storage_root; }

    public String getUrlPathPrefix() { return url_path_prefix; }
    public void setUrlPathPrefix(String url_path_prefix) { this.url_path_prefix = url_path_prefix; }

    public String getPublicBaseUrl() { return public_base_url; }
    public void setPublicBaseUrl(String public_base_url) { this.public_base_url = public_base_url; }

    public int getMaxImagesPerObject() { return max_images_per_object; }
    public void setMaxImagesPerObject(int max_images_per_object) { this.max_images_per_object = max_images_per_object; }

    public long getMaxFileSizeBytes() { return max_file_size_bytes; }
    public void setMaxFileSizeBytes(long max_file_size_bytes) { this.max_file_size_bytes = max_file_size_bytes; }

    public List<String> getAllowedContentTypes() { return allowed_content_types; }
    public void setAllowedContentTypes(List<String> allowed_content_types) { this.allowed_content_types = allowed_content_types; }
}
