package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametreV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Parameter endpoints nested under monitored objects.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/objets/{objetId}/parametres")
public class V1ParametreController {

    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ManageParameterUseCase manage_parameter_use_case;
    private final V1PlatformContextService v1_platform_context_service;

    public V1ParametreController(
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ManageParameterUseCase manage_parameter_use_case,
            V1PlatformContextService v1_platform_context_service
    ) {
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.manage_parameter_use_case = manage_parameter_use_case;
        this.v1_platform_context_service = v1_platform_context_service;
    }

    @GetMapping
    public Mono<ResponseEntity<List<ParametreV1>>> list(
            ServerWebExchange exchange,
            @PathVariable UUID objetId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        List<ParametreV1> parametres = manage_parameter_use_case.listParameters(platform_id, objetId, null).stream()
                .map(V1Mapper::toParametre)
                .toList();
        return Mono.just(ResponseEntity.ok(parametres));
    }

    @GetMapping("/{parametreId}")
    public Mono<ResponseEntity<ParametreV1>> get(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @PathVariable UUID parametreId
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        ObjectParameter parameter = manage_parameter_use_case.getParameter(platform_id, objetId, parametreId)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paramètre introuvable."));
        return Mono.just(ResponseEntity.ok(V1Mapper.toParametre(parameter)));
    }

    @PostMapping
    public Mono<ResponseEntity<ParametreV1>> create(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @RequestBody Map<String, Object> body
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        String nom = requireString(body, "nom");
        String type = requireString(body, "type").toUpperCase();
        String last_value = body.getOrDefault("derniereValeur", "{}").toString();
        ObjectParameter parameter = switch (type) {
            case "NUMERIQUE", "NUMERIC" -> manage_parameter_use_case.createNumericParameter(
                    platform_id, objetId, nom, last_value, BigDecimal.valueOf(0.01)
            );
            case "GEOSPATIAL" -> manage_parameter_use_case.createGeospatialParameter(
                    platform_id, objetId, nom, last_value
            );
            case "CHAINE", "STRING" -> manage_parameter_use_case.createStringParameter(
                    platform_id, objetId, nom, last_value
            );
            default -> throw new IllegalArgumentException("Type de paramètre inconnu: " + type);
        };
        return Mono.just(ResponseEntity.status(HttpStatus.CREATED).body(V1Mapper.toParametre(parameter)));
    }

    @PutMapping("/{parametreId}")
    public Mono<ResponseEntity<ParametreV1>> update(
            ServerWebExchange exchange,
            @PathVariable UUID objetId,
            @PathVariable UUID parametreId,
            @RequestBody Map<String, Object> body
    ) {
        UUID platform_id = resolvePlatformId(exchange);
        requireObject(platform_id, objetId);
        ObjectParameter parameter;
        if (body.containsKey("nom")) {
            parameter = manage_parameter_use_case.updateParameterName(
                    platform_id, objetId, parametreId, requireString(body, "nom")
            );
        } else if (body.containsKey("derniereValeur")) {
            parameter = manage_parameter_use_case.updateParameterValue(
                    platform_id, objetId, parametreId, body.get("derniereValeur").toString()
            );
        } else {
            throw new IllegalArgumentException("Aucun champ modifiable fourni.");
        }
        return Mono.just(ResponseEntity.ok(V1Mapper.toParametre(parameter)));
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

    private static String requireString(Map<String, Object> body, String field) {
        Object value = body.get(field);
        if (value == null || value.toString().isBlank()) {
            throw new IllegalArgumentException(field + " est requis.");
        }
        return value.toString().trim();
    }
}
