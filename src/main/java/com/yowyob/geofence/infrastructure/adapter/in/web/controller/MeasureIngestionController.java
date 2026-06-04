package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.IngestMeasurementResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Ingestion endpoint: devices POST a JSON object of parameter name -&gt; value. Each
 * value is stored, the parameter's last value updated, rules evaluated and alerts
 * raised. Blocking work (persistence + webhook dispatch) is run off the event loop.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@RestController
@RequestMapping("/api/objects/{objectId}/measures")
public class MeasureIngestionController {

    private final IngestMeasurementsUseCase use_case;

    public MeasureIngestionController(IngestMeasurementsUseCase use_case) {
        this.use_case = use_case;
    }

    @PostMapping
    public Mono<ResponseEntity<IngestMeasurementResponse>> ingest(
            @PathVariable("objectId") UUID objectId,
            @RequestBody Map<String, Object> values,
            @RequestParam(value = "recordedAt", required = false) String recordedAt
    ) {
        Instant timestamp = recordedAt == null || recordedAt.isBlank() ? null : Instant.parse(recordedAt);
        return Mono.fromCallable(() -> use_case.ingest(objectId, values, timestamp))
                .subscribeOn(Schedulers.boundedElastic())
                .map(result -> ResponseEntity.accepted().body(IngestMeasurementResponse.fromDomain(result)));
    }
}
