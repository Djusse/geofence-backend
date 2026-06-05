package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.IngestionResult;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@WebFluxTest(MeasureIngestionController.class)
@Import(GlobalExceptionHandler.class)
class MeasureIngestionControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private IngestMeasurementsUseCase useCase;

    @Test
    void acceptsMeasurementBatch() {
        UUID objectId = UUID.randomUUID();
        IngestionResult result = new IngestionResult(
                objectId,
                List.of("temp", "status"),
                List.of("temp", "status"),
                List.of(),
                List.of(),
                List.of(),
                1,
                Instant.now()
        );
        when(useCase.ingest(eq(objectId), any(), any())).thenReturn(result);

        webTestClient.post().uri("/api/objects/" + objectId + "/measures")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"temp\":42,\"status\":\"ON\"}")
                .exchange()
                .expectStatus().isAccepted()
                .expectBody()
                .jsonPath("$.object_id").isEqualTo(objectId.toString())
                .jsonPath("$.alerts_raised").isEqualTo(1)
                .jsonPath("$.accepted.length()").isEqualTo(2)
                .jsonPath("$.stored.length()").isEqualTo(2);
    }
}
