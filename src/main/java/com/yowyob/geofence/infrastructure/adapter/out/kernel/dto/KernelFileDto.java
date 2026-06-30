package com.yowyob.geofence.infrastructure.adapter.out.kernel.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.UUID;

/**
 * DTO representing a file stored via the Kernel {@code /api/files} endpoint.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class KernelFileDto {

    @JsonProperty("fileId")
    private UUID fileId;

    @JsonProperty("fileName")
    private String fileName;

    @JsonProperty("contentType")
    private String contentType;

    @JsonProperty("sizeBytes")
    private long sizeBytes;

    @JsonProperty("url")
    private String url;

    @JsonProperty("storagePath")
    private String storagePath;

    // ── Getters & Setters ─────────────────────────────────────────────────────

    public UUID getFileId() { return fileId; }
    public void setFileId(UUID fileId) { this.fileId = fileId; }

    public String getFileName() { return fileName; }
    public void setFileName(String fileName) { this.fileName = fileName; }

    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }

    public long getSizeBytes() { return sizeBytes; }
    public void setSizeBytes(long sizeBytes) { this.sizeBytes = sizeBytes; }

    public String getUrl() { return url; }
    public void setUrl(String url) { this.url = url; }

    public String getStoragePath() { return storagePath; }
    public void setStoragePath(String storagePath) { this.storagePath = storagePath; }
}
