package com.yowyob.geofence.infrastructure.adapter.out.kernel;

import com.yowyob.geofence.domain.model.StoredFile;
import com.yowyob.geofence.domain.port.out.KernelFileStoragePort;
import com.yowyob.geofence.infrastructure.adapter.out.kernel.dto.KernelFileDto;
import com.yowyob.geofence.infrastructure.adapter.out.kernel.dto.KernelResponseDto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * Adapter implementing {@link KernelFileStoragePort} by forwarding file uploads to the
 * Kernel's {@code POST /api/files} endpoint using multipart form data.
 *
 * <p>The Kernel is the single source of truth for binary assets across all
 * Yowyob applications; Yowfencer stores only the Kernel-assigned {@code fileId}
 * and the public URL locally.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Component
public class KernelFileStorageAdapter implements KernelFileStoragePort {

    private final WebClient webClient;

    public KernelFileStorageAdapter(@Qualifier("kernelWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public StoredFile upload(
            UUID objectId,
            UUID imageId,
            String contentType,
            byte[] content,
            String userToken
    ) {
        // Build the multipart body expected by POST /api/files
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new ByteArrayResource(content) {
            @Override
            public String getFilename() {
                return imageId.toString();
            }
        }).contentType(MediaType.parseMediaType(contentType));
        builder.part("objectId", objectId.toString());

        KernelResponseDto<KernelFileDto> response = webClient.post()
                .uri("/api/files")
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userToken))
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(BodyInserters.fromMultipartData(builder.build()))
                .retrieve()
                .onStatus(HttpStatusCode::isError, resp -> resp.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException(
                                "Kernel file upload failed (" + resp.statusCode().value() + "): " + body))))
                .bodyToMono(new ParameterizedTypeReference<KernelResponseDto<KernelFileDto>>() {})
                .block();

        if (response == null || response.getData() == null) {
            throw new RuntimeException("Kernel returned empty response for file upload.");
        }
        KernelFileDto dto = response.getData();
        // Use fileId as the storagePath key so delete() can reference it later
        String storage_path = dto.getFileId() != null ? dto.getFileId().toString() : imageId.toString();
        String url = dto.getUrl() != null ? dto.getUrl() : "";
        long size = dto.getSizeBytes() > 0 ? dto.getSizeBytes() : content.length;
        return new StoredFile(storage_path, url, size);
    }

    @Override
    public void delete(String kernelFileId, String userToken) {
        if (kernelFileId == null || kernelFileId.isBlank()) {
            return;
        }
        webClient.delete()
                .uri("/api/files/{fileId}", kernelFileId)
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userToken))
                .retrieve()
                .onStatus(HttpStatusCode::isError, resp -> resp.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException(
                                "Kernel file delete failed (" + resp.statusCode().value() + "): " + body))))
                .bodyToMono(Void.class)
                .block();
    }

    private String formatBearerToken(String token) {
        if (token == null) return "";
        String t = token.trim();
        return t.toLowerCase().startsWith("bearer ") ? t : "Bearer " + t;
    }
}
