package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.ObjectImage;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase.ImageUpload;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.ObjectImageResponse;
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
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.UUID;

/**
 * REST controller for managing the images of a platform object.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@RestController
@RequestMapping("/api/platforms/{platformId}/objects/{objectId}/images")
public class ObjectImageController {

    private final ManageObjectImagesUseCase manage_object_images_use_case;

    public ObjectImageController(ManageObjectImagesUseCase manage_object_images_use_case) {
        this.manage_object_images_use_case = manage_object_images_use_case;
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<ObjectImageResponse>> uploadImage(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @RequestPart("file") FilePart file
    ) {
        String content_type = file.headers().getContentType() != null
                ? file.headers().getContentType().toString()
                : null;
        return DataBufferUtils.join(file.content())
                .map(ObjectImageController::toBytes)
                .map(bytes -> {
                    ImageUpload upload = new ImageUpload(file.filename(), content_type, bytes.length, bytes);
                    ObjectImage image = manage_object_images_use_case.addImage(platform_id, object_id, upload);
                    return ResponseEntity.status(HttpStatus.CREATED).body(ObjectImageResponse.fromDomain(image));
                });
    }

    @GetMapping
    public Mono<ResponseEntity<List<ObjectImageResponse>>> listImages(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id
    ) {
        List<ObjectImageResponse> response = manage_object_images_use_case.listImages(platform_id, object_id).stream()
                .map(ObjectImageResponse::fromDomain)
                .toList();
        return Mono.just(ResponseEntity.ok(response));
    }

    @GetMapping("/{imageId}")
    public Mono<ResponseEntity<ObjectImageResponse>> getImage(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("imageId") UUID image_id
    ) {
        ObjectImage image = manage_object_images_use_case.getImage(platform_id, object_id, image_id);
        return Mono.just(ResponseEntity.ok(ObjectImageResponse.fromDomain(image)));
    }

    @DeleteMapping("/{imageId}")
    public Mono<ResponseEntity<Void>> deleteImage(
            @PathVariable("platformId") UUID platform_id,
            @PathVariable("objectId") UUID object_id,
            @PathVariable("imageId") UUID image_id
    ) {
        manage_object_images_use_case.deleteImage(platform_id, object_id, image_id);
        return Mono.just(ResponseEntity.noContent().build());
    }

    private static byte[] toBytes(DataBuffer buffer) {
        byte[] bytes = new byte[buffer.readableByteCount()];
        buffer.read(bytes);
        DataBufferUtils.release(buffer);
        return bytes;
    }
}
