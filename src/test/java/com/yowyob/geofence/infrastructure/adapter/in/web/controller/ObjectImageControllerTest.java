package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.ImageLimitExceededException;
import com.yowyob.geofence.domain.exception.ImageTooLargeException;
import com.yowyob.geofence.domain.exception.ObjectImageNotFoundException;
import com.yowyob.geofence.domain.exception.UnsupportedImageTypeException;
import com.yowyob.geofence.domain.model.ObjectImage;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase.ImageUpload;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.MediaType;
import org.springframework.http.client.MultipartBodyBuilder;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;
import org.springframework.web.reactive.function.BodyInserters;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@WebFluxTest(ObjectImageController.class)
@Import(GlobalExceptionHandler.class)
class ObjectImageControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManageObjectImagesUseCase manageObjectImagesUseCase;

    private BodyInserters.MultipartInserter pngBody() {
        MultipartBodyBuilder builder = new MultipartBodyBuilder();
        builder.part("file", new ByteArrayResource(new byte[]{1, 2, 3, 4}) {
            @Override
            public String getFilename() {
                return "photo.png";
            }
        }).contentType(MediaType.IMAGE_PNG);
        return BodyInserters.fromMultipartData(builder.build());
    }

    @Test
    void shouldUploadImage() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        ObjectImage image = ObjectImage.create(
                UUID.randomUUID(), object_id, "photo.png", "p", "/media/x.png", "image/png", 4, 0
        );
        when(manageObjectImagesUseCase.addImage(eq(platform_id), eq(object_id), any(ImageUpload.class)))
                .thenReturn(image);

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects/{objectId}/images", platform_id, object_id)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(pngBody())
                .exchange()
                .expectStatus().isCreated()
                .expectBody()
                .jsonPath("$.content_type").isEqualTo("image/png")
                .jsonPath("$.url").isEqualTo("/media/x.png");
    }

    @Test
    void shouldReturnConflictWhenLimitExceeded() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        when(manageObjectImagesUseCase.addImage(any(), any(), any()))
                .thenThrow(new ImageLimitExceededException("Image limit reached"));

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects/{objectId}/images", platform_id, object_id)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(pngBody())
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("IMAGE_LIMIT_EXCEEDED");
    }

    @Test
    void shouldReturnUnsupportedMediaTypeForBadImage() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        when(manageObjectImagesUseCase.addImage(any(), any(), any()))
                .thenThrow(new UnsupportedImageTypeException("bad type"));

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects/{objectId}/images", platform_id, object_id)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(pngBody())
                .exchange()
                .expectStatus().isEqualTo(415)
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("UNSUPPORTED_IMAGE_TYPE");
    }

    @Test
    void shouldReturnPayloadTooLarge() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        when(manageObjectImagesUseCase.addImage(any(), any(), any()))
                .thenThrow(new ImageTooLargeException("too large"));

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects/{objectId}/images", platform_id, object_id)
                .contentType(MediaType.MULTIPART_FORM_DATA)
                .body(pngBody())
                .exchange()
                .expectStatus().isEqualTo(413)
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("IMAGE_TOO_LARGE");
    }

    @Test
    void shouldListImages() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        ObjectImage image = ObjectImage.create(
                UUID.randomUUID(), object_id, "a.png", "p", "/media/a.png", "image/png", 4, 0
        );
        when(manageObjectImagesUseCase.listImages(platform_id, object_id)).thenReturn(List.of(image));

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects/{objectId}/images", platform_id, object_id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].file_name").isEqualTo("a.png");
    }

    @Test
    void shouldGetImage() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        UUID image_id = UUID.randomUUID();
        ObjectImage image = new ObjectImage(
                image_id, object_id, "a.png", "p", "/media/a.png", "image/png", 4, 0, Instant.now()
        );
        when(manageObjectImagesUseCase.getImage(platform_id, object_id, image_id)).thenReturn(image);

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects/{objectId}/images/{imageId}", platform_id, object_id, image_id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.id").isEqualTo(image_id.toString());
    }

    @Test
    void shouldReturnNotFoundWhenImageMissing() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        UUID image_id = UUID.randomUUID();
        when(manageObjectImagesUseCase.getImage(platform_id, object_id, image_id))
                .thenThrow(new ObjectImageNotFoundException("Image not found"));

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects/{objectId}/images/{imageId}", platform_id, object_id, image_id)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("IMAGE_NOT_FOUND");
    }

    @Test
    void shouldDeleteImage() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        UUID image_id = UUID.randomUUID();
        doNothing().when(manageObjectImagesUseCase).deleteImage(platform_id, object_id, image_id);

        webTestClient.delete()
                .uri("/api/platforms/{platformId}/objects/{objectId}/images/{imageId}", platform_id, object_id, image_id)
                .exchange()
                .expectStatus().isNoContent();
    }
}
