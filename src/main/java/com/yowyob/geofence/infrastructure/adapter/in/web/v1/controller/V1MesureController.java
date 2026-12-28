package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import org.springframework.web.server.ServerWebExchange;
import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.RequestLanguage;
import com.yowyob.geofence.application.service.support.AllowedValueMatcher;
import com.yowyob.geofence.application.service.support.MeasurementValueParser;
import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.ParameterNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.IngestionResult;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponseIngestionLotV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponsePingV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RequeteIngestionLotV1;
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
import java.util.ArrayList;
import java.util.List;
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

    static final int MAX_BATCH_SIZE = 50;

    private final IngestMeasurementsUseCase ingest_measurements_use_case;
    private final DevicePersistencePort device_persistence_port;
    private final ParameterPersistencePort parameter_persistence_port;
    private final PossibleValuePersistencePort possible_value_persistence_port;
    private final MeasurementValueParser value_parser;

    public V1MesureController(
            IngestMeasurementsUseCase ingest_measurements_use_case,
            DevicePersistencePort device_persistence_port,
            ParameterPersistencePort parameter_persistence_port,
            PossibleValuePersistencePort possible_value_persistence_port,
            MeasurementValueParser value_parser
    ) {
        this.ingest_measurements_use_case = ingest_measurements_use_case;
        this.device_persistence_port = device_persistence_port;
        this.parameter_persistence_port = parameter_persistence_port;
        this.possible_value_persistence_port = possible_value_persistence_port;
        this.value_parser = value_parser;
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

        return Mono.fromCallable(() -> ingestSingle(objetId, body))
                .subscribeOn(Schedulers.boundedElastic())
                .map(result -> ResponseEntity.ok(Map.of(
                        "accepte", true,
                        "mesureId", UUID.randomUUID().toString(),
                        "alertesDeclenchees", result.alertsRaised()
                )));
    }

    @PostMapping("/{objetId}/lot")
    public Mono<ResponseEntity<ReponseIngestionLotV1>> ingestBatch(
            @PathVariable UUID objetId,
            @RequestBody RequeteIngestionLotV1 body,
            @RequestParam(required = false) String apiKey,
            @RequestHeader(value = "X-Api-Key", required = false) String header_api_key,
            ServerWebExchange exchange
    ) {
        authenticateDevice(objetId, apiKey, header_api_key);

        if (body.mesures() == null || body.mesures().isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Au moins une mesure est requise.");
        }
        if (body.mesures().size() > MAX_BATCH_SIZE) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Maximum " + MAX_BATCH_SIZE + " mesures par lot."
            );
        }

        return Mono.fromCallable(() -> ingestBatchSync(objetId, body.mesures(), RequestLanguage.of(exchange)))
                .subscribeOn(Schedulers.boundedElastic())
                .map(ResponseEntity::ok);
    }

    private ReponseIngestionLotV1 ingestBatchSync(UUID objet_id, List<RequeteIngestionMesureV1> mesures,
                                                  Messages.Lang lang) {
        int accepte = 0;
        int alertes = 0;
        List<ReponseIngestionLotV1.EchecIngestionV1> echecs = new ArrayList<>();

        for (RequeteIngestionMesureV1 mesure : mesures) {
            try {
                IngestionResult result = ingestSingle(objet_id, mesure);
                accepte++;
                alertes += result.alertsRaised();
            } catch (ResponseStatusException exception) {
                echecs.add(new ReponseIngestionLotV1.EchecIngestionV1(
                        mesure.parametreId(),
                        mesure.parametreNom(),
                        Messages.translate(exception.getReason(), lang)
                ));
            } catch (RuntimeException exception) {
                echecs.add(new ReponseIngestionLotV1.EchecIngestionV1(
                        mesure.parametreId(),
                        mesure.parametreNom(),
                        Messages.translate(
                                exception.getMessage() == null ? "Erreur d'ingestion." : exception.getMessage(), lang)
                ));
            }
        }

        return new ReponseIngestionLotV1(accepte, alertes, echecs);
    }

    private IngestionResult ingestSingle(UUID objet_id, RequeteIngestionMesureV1 body) {
        ObjectParameter parameter;
        if (body.parametreId() != null) {
            parameter = parameter_persistence_port.findById(body.parametreId())
                    .orElseThrow(() -> new ParameterNotFoundException("Paramètre introuvable: " + body.parametreId()));
            if (!parameter.object_id().equals(objet_id)) {
                throw new ParameterNotFoundException("Paramètre non associé à l'objet " + objet_id);
            }
        } else if (body.parametreNom() != null) {
            parameter = parameter_persistence_port.findAllByObjectId(objet_id).stream()
                    .filter(p -> p.name().equals(body.parametreNom()))
                    .findFirst()
                    .orElseThrow(() -> new ParameterNotFoundException("Paramètre introuvable avec le nom: " + body.parametreNom()));
        } else {
            throw new IllegalArgumentException("Le parametreId ou parametreNom doit être fourni");
        }

        Instant recorded_at = body.timestamp() == null ? Instant.now() : body.timestamp();
        Map<String, Object> values = Map.of(parameter.name(), checkedValue(parameter, body.valeur()));
        return ingest_measurements_use_case.ingest(objet_id, values, recorded_at);
    }

    /**
     * P6 : the documented V1 contract answers 400 when the value does not match the parameter
     * type or falls outside {@code valeursAutorisees}. The historical ingestion pipeline silently
     * ignores such values, so the rejection must happen here, before reaching it.
     *
     * @return the value to ingest: a state is replaced by the parameter's own spelling of it
     */
    private Object checkedValue(ObjectParameter parameter, Object valeur) {
        if (valeur == null) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La valeur de la mesure est requise.");
        }
        try {
            switch (parameter.parameter_type()) {
                case NUMERIC -> value_parser.parseNumeric(valeur);
                case STRING -> {
                    return allowedValue(parameter, value_parser.parseString(valeur));
                }
                case GEOSPATIAL -> value_parser.parsePoint(valeur);
            }
            return valeur;
        } catch (IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, exception.getMessage(), exception);
        }
    }

    /**
     * Rejects a STRING value that is not part of the configured allowed values. Parameters with
     * no configured list accept any non-blank value (backward-compatible behaviour).
     */
    private String allowedValue(ObjectParameter parameter, String value) {
        List<PossibleValue> allowed = possible_value_persistence_port.findAllByStringParameterId(parameter.id());
        if (allowed.isEmpty()) {
            return value;
        }
        return AllowedValueMatcher.match(value, allowed).orElseThrow(() -> new IllegalArgumentException(
                "La valeur '" + value + "' n'est pas autorisée pour le paramètre '"
                        + parameter.name() + "'. Valeurs autorisées : "
                        + allowed.stream().map(PossibleValue::value).toList()
        ));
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
