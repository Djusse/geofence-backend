package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.InstantiateTemplateUseCase;
import com.yowyob.geofence.domain.port.in.InstantiationResult;
import com.yowyob.geofence.domain.port.in.ParameterInstantiationInput;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametreInstanciationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponseInstanciationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RequeteInstanciationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Controller for B2B instance creation.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-13
 */
@RestController
@RequestMapping("/v1/instances")
public class V1InstanceController {

    private final InstantiateTemplateUseCase instantiate_template_use_case;

    public V1InstanceController(InstantiateTemplateUseCase instantiate_template_use_case) {
        this.instantiate_template_use_case = instantiate_template_use_case;
    }

    @PostMapping
    public Mono<ResponseEntity<ReponseInstanciationV1>> instantiate(
            ServerWebExchange exchange,
            @RequestBody RequeteInstanciationV1 requete
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        if (authentication.role() != UserRole.DEVELOPER || authentication.platform_id() == null) {
            return Mono.error(new ResponseStatusException(HttpStatus.FORBIDDEN, "Seules les plateformes peuvent appeler cet endpoint."));
        }

        UUID templateId;
        try {
            templateId = UUID.fromString(requete.typeObjetId());
        } catch (IllegalArgumentException e) {
            return Mono.error(new ResponseStatusException(HttpStatus.BAD_REQUEST, "typeObjetId invalide."));
        }

        List<ParameterInstantiationInput> paramInputs = new ArrayList<>();
        if (requete.parametres() != null) {
            for (ParametreInstanciationV1 p : requete.parametres()) {
                UUID templateParamId = null;
                if (p.typeParametreId() != null) {
                    try {
                        templateParamId = UUID.fromString(p.typeParametreId());
                    } catch (Exception ignored) {
                    }
                }

                Map<String, Object> rulesConfig = new HashMap<>();
                if (p.configuration() != null) {
                    rulesConfig.put("configuration", p.configuration());
                }
                if (p.regles() != null) {
                    rulesConfig.put("regles", p.regles());
                }

                paramInputs.add(new ParameterInstantiationInput(
                        templateParamId,
                        p.nom(),
                        p.type(),
                        rulesConfig
                ));
            }
        }

        UUID platformId = authentication.platform_id();
        // Appel bloquant (JPA + transaction unique) : hors du thread réactif.
        return Mono.fromCallable(() -> instantiate_template_use_case.instantiate(
                        platformId,
                        templateId,
                        requete.nom(),
                        requete.identifiantUtilisateur(),
                        paramInputs
                ))
                .subscribeOn(Schedulers.boundedElastic())
                .map(result -> ResponseEntity.status(HttpStatus.CREATED).body(new ReponseInstanciationV1(
                        result.objectId(),
                        new ReponseInstanciationV1.DispositifV1(
                                result.deviceApiKey(),
                                result.ingestionUrl()
                        ),
                        result.configurationMobile()
                )));
    }
}
