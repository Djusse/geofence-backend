package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.ParameterNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponsePingV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RequeteIngestionMesureV1;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Device measurement ingestion for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/mesures")
public class V1MesureController {

    private final IngestMeasurementsUseCase ingest_measurements_use_case;
    private final DevicePersistencePort device_persistence_port;
    private final ParameterPersistencePort parameter_persistence_port;

    public V1MesureController(
            IngestMeasurementsUseCase ingest_measurements_use_case,
            DevicePersistencePort device_persistence_port,
            ParameterPersistencePort parameter_persistence_port
    ) {
        this.ingest_measurements_use_case = ingest_measurements_use_case;
        this.device_persistence_port = device_persistence_port;
        this.parameter_persistence_port = parameter_persistence_port;
    }

    @GetMapping("/{objetId}/ping")
    public Mono<ResponseEntity<ReponsePingV1>> ping(
            @PathVariable UUID objetId,
            @RequestParam(required = false) String apiKey,
            @RequestHeader(value = "X-Api-Key", required = false) String header_api_key
    ) {
        authenticateDevice(objetId, apiKey, header_api_key);
        return Mono.just(ResponseEntity.ok(new ReponsePingV1(true)));
    }

    @PostMapping("/{objetId}")
    public Mono<ResponseEntity<Map<String, Object>>> ingest(
            @PathVariable UUID objetId,
            @RequestBody RequeteIngestionMesureV1 body,
            @RequestParam(required = false) String apiKey,
            @RequestHeader(value = "X-Api-Key", required = false) String header_api_key
    ) {
        authenticateDevice(objetId, apiKey, header_api_key);

        ObjectParameter parameter = parameter_persistence_port.findById(body.parametreId())
                .orElseThrow(() -> new ParameterNotFoundException("Paramètre introuvable: " + body.parametreId()));
        if (!parameter.object_id().equals(objetId)) {
            throw new ParameterNotFoundException("Paramètre non associé à l'objet " + objetId);
        }

        Instant recorded_at = body.timestamp() == null ? Instant.now() : body.timestamp();
        Map<String, Object> values = Map.of(parameter.name(), body.valeur());

        return Mono.fromCallable(() -> ingest_measurements_use_case.ingest(objetId, values, recorded_at))
                .subscribeOn(Schedulers.boundedElastic())
                .map(result -> ResponseEntity.ok(Map.of(
                        "accepte", true,
                        "mesureId", UUID.randomUUID().toString(),
                        "alertesDeclenchees", result.alertsRaised()
                )));
    }

    private Device authenticateDevice(UUID objet_id, String query_api_key, String header_api_key) {
        String resolved_api_key = resolveApiKey(query_api_key, header_api_key);
        Device device = device_persistence_port.findByApiKey(resolved_api_key)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Clé API invalide."));
        if (!device.object_id().equals(objet_id)) {
            throw new DeviceNotFoundException("Appareil non associé à l'objet " + objet_id);
        }
        if (!device.isActive()) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Appareil inactif.");
        }
        return device;
    }

    private static String resolveApiKey(String query_api_key, String header_api_key) {
        if (query_api_key != null && !query_api_key.isBlank()) {
            return query_api_key.trim();
        }
        if (header_api_key != null && !header_api_key.isBlank()) {
            return header_api_key.trim();
        }
        throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Clé API requise.");
    }
}
