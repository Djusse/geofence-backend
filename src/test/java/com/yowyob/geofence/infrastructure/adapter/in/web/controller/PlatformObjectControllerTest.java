package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.PlatformObjectLimitExceededException;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PlatformObjectSummary;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.when;

@WebFluxTest(PlatformObjectController.class)
@Import(GlobalExceptionHandler.class)
class PlatformObjectControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManagePlatformObjectUseCase managePlatformObjectUseCase;

    @Test
    void shouldRegisterObjectSuccessfully() {
        UUID platform_id = UUID.randomUUID();
        UUID external_id = UUID.randomUUID();
        PlatformObject object = new PlatformObject(
                UUID.randomUUID(), platform_id, "Truck", external_id, true, Instant.now(), Instant.now()
        );

        when(managePlatformObjectUseCase.registerObject(eq(platform_id), eq("Truck"), eq(external_id)))
                .thenReturn(object);

        String body = """
                {
                    "name": "Truck",
                    "external_identifier": "%s"
                }
                """.formatted(external_id);

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects", platform_id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(body)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("Truck")
                .jsonPath("$.external_identifier").isEqualTo(external_id.toString());
    }

    @Test
    void shouldReturnConflictWhenObjectLimitExceeded() {
        UUID platform_id = UUID.randomUUID();
        when(managePlatformObjectUseCase.registerObject(any(), any(), any()))
                .thenThrow(new PlatformObjectLimitExceededException("Object limit reached"));

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects", platform_id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"name":"Obj","external_identifier":"%s"}
                        """.formatted(UUID.randomUUID()))
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("OBJECT_LIMIT_EXCEEDED");
    }

    @Test
    void shouldGetObjectSummary() {
        UUID platform_id = UUID.randomUUID();
        when(managePlatformObjectUseCase.getObjectSummary(platform_id))
                .thenReturn(new PlatformObjectSummary(2, 1, 1, 5, 3));

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects/summary", platform_id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.total_objects").isEqualTo(2)
                .jsonPath("$.remaining_slots").isEqualTo(3);
    }

    @Test
    void shouldListObjects() {
        UUID platform_id = UUID.randomUUID();
        PlatformObject object = PlatformObject.create(platform_id, "A", UUID.randomUUID());
        when(managePlatformObjectUseCase.listObjects(platform_id)).thenReturn(List.of(object));

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects", platform_id)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$[0].name").isEqualTo("A");
    }

    @Test
    void shouldReturnNotFoundWhenObjectMissing() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        when(managePlatformObjectUseCase.getObject(platform_id, object_id)).thenReturn(Optional.empty());

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects/{objectId}", platform_id, object_id)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void shouldDeleteObject() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        doNothing().when(managePlatformObjectUseCase).deleteObject(platform_id, object_id);

        webTestClient.delete()
                .uri("/api/platforms/{platformId}/objects/{objectId}", platform_id, object_id)
                .exchange()
                .expectStatus().isNoContent();
    }
}
