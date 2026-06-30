package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase.ImageUpload;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PhotoObjetV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * Object photo endpoints for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/objets/{objetId}/photos")
public class V1ObjetPhotoController {

    private final ManageObjectImagesUseCase manage_object_images_use_case;
    private final V1PlatformContextService v1_platform_context_service;

    public V1ObjetPhotoController(
            ManageObjectImagesUseCase manage_object_images_use_case,
            V1PlatformContextService v1_platform_context_service
    ) {
        this.manage_object_images_use_case = manage_object_images_use_case;
        this.v1_platform_context_service = v1_platform_context_service;
    }

    @GetMapping
    public Mono<ResponseEntity<List<PhotoObjetV1>>> listPhotos(
            ServerWebExchange exchange,
            @PathVariable UUID objetId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        List<PhotoObjetV1> photos = manage_object_images_use_case.listImages(platform_id, objetId).stream()
                .map(PhotoObjetV1::fromDomain)
                .toList();
        return Mono.just(ResponseEntity.ok(photos));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<PhotoObjetV1>> uploadPhoto(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestPart("file") FilePart file
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        String content_type = file.headers().getContentType() != null
                ? file.headers().getContentType().toString()
                : null;
        return DataBufferUtils.join(file.content())
                .map(V1ObjetPhotoController::toBytes)
                .map(bytes -> {
                    ImageUpload upload = new ImageUpload(file.filename(), content_type, bytes.length, bytes);
                    return ResponseEntity.status(HttpStatus.CREATED).body(
                            PhotoObjetV1.fromDomain(
                                    manage_object_images_use_case.addImage(platform_id, objetId, upload)
                            )
                    );
                });
    }

    @DeleteMapping("/{photoId}")
    public Mono<ResponseEntity<Void>> deletePhoto(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @PathVariable UUID photoId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        manage_object_images_use_case.deleteImage(platform_id, objetId, photoId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    private UUID resolvePlatformId(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
    }

    private static byte[] toBytes(DataBuffer buffer) {
        byte[] bytes = new byte[buffer.readableByteCount()];
        buffer.read(bytes);
        DataBufferUtils.release(buffer);
        return bytes;
    }
}
