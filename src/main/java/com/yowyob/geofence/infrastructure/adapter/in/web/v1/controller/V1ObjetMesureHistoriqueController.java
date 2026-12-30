package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.MesureV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Measurement history for monitored objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/objets/{objetId}/mesures")
public class V1ObjetMesureHistoriqueController {

    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ParameterPersistencePort parameter_persistence_port;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;
    private final V1PlatformContextService v1_platform_context_service;

    public V1ObjetMesureHistoriqueController(
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ParameterPersistencePort parameter_persistence_port,
            ParameterMeasurementPersistencePort measurement_persistence_port,
            V1PlatformContextService v1_platform_context_service
    ) {
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.parameter_persistence_port = parameter_persistence_port;
        this.measurement_persistence_port = measurement_persistence_port;
        this.v1_platform_context_service = v1_platform_context_service;
    }

    @GetMapping
    public Mono<ResponseEntity<List<MesureV1>>> history(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestParam UUID parametreId,
            @RequestParam String dateDebut,
            @RequestParam String dateFin,
            @RequestParam(defaultValue = "1000") int limite,
            @RequestParam(defaultValue = "false") boolean echantillonnage
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        parameter_persistence_port.findById(parametreId)
                .filter(parameter -> parameter.object_id().equals(objetId))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paramètre introuvable."));

        Instant from = Instant.parse(dateDebut);
        Instant to = Instant.parse(dateFin);
        int kept = Math.clamp(limite, 1, 1000);
        // Too many readings for the limit: the most recent ones, or a sample of the whole period (charts).
        List<ParameterMeasurement> period = echantillonnage
                ? measurement_persistence_port.findSampledBetween(parametreId, from, to, kept)
                : measurement_persistence_port.findLastBetween(parametreId, from, to, kept);
        List<MesureV1> mesures = period.stream()
                .map(measurement -> V1Mapper.toMesure(measurement, objetId, null))
                .toList();
        return Mono.just(ResponseEntity.ok(mesures));
    }

    /** Latest value of each parameter of the object; parameters never measured are absent. */
    @GetMapping("/dernieres")
    public Mono<ResponseEntity<List<MesureV1>>> latest(ServerWebExchange exchange, @PathVariable UUID objetId) {
        requireObject(resolvePlatformId(exchange), objetId);
        List<MesureV1> mesures = parameter_persistence_port.findAllByObjectId(objetId).stream()
                .map(parameter -> measurement_persistence_port.findLatestByParameterId(parameter.id()))
                .flatMap(Optional::stream)
                .map(measurement -> V1Mapper.toMesure(measurement, objetId, null))
                .toList();
        return Mono.just(ResponseEntity.ok(mesures));
    }

    private UUID resolvePlatformId(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
    }

    private PlatformObject requireObject(UUID platform_id, UUID object_id) {
        return manage_platform_object_use_case.getObject(platform_id, object_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Objet introuvable."));
    }
}
