package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.RequestLanguage;
import com.yowyob.geofence.application.service.V1AbonnementService;
import com.yowyob.geofence.application.service.V1PlansCatalog;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.EntreeHistoriqueAbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlanAbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.List;
import java.util.Map;

/**
 * Subscription endpoints for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1")
public class V1AbonnementController {

    private final V1AbonnementService v1_abonnement_service;
    private final V1PlansCatalog v1_plans_catalog;

    public V1AbonnementController(
            V1AbonnementService v1_abonnement_service,
            V1PlansCatalog v1_plans_catalog
    ) {
        this.v1_abonnement_service = v1_abonnement_service;
        this.v1_plans_catalog = v1_plans_catalog;
    }

    @GetMapping("/abonnement")
    public Mono<ResponseEntity<AbonnementV1>> getAbonnement(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return Mono.fromCallable(() -> v1_abonnement_service.getAbonnement(
                authentication.user_id(),
                authentication.role(),
                authentication.platform_id(),
                authentication.raw_jwt_token()
        ).localized(RequestLanguage.of(exchange))).map(ResponseEntity::ok).subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/abonnement/historique")
    public Mono<ResponseEntity<List<EntreeHistoriqueAbonnementV1>>> getHistorique(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return Mono.fromCallable(() -> v1_abonnement_service.getHistorique(
                authentication.user_id(), authentication.role()
        )).map(ResponseEntity::ok).subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping("/abonnement/changer-plan")
    public Mono<ResponseEntity<AbonnementV1>> changerPlan(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        String nouveau_plan_id = (String) body.get("nouveauPlanId");
        if (nouveau_plan_id == null || nouveau_plan_id.isBlank()) {
            throw new IllegalArgumentException("nouveauPlanId est requis.");
        }
        String plan_id = nouveau_plan_id.trim();
        return Mono.fromCallable(() -> v1_abonnement_service.changerPlan(
                authentication.user_id(),
                authentication.role(),
                authentication.platform_id(),
                plan_id
        ).localized(RequestLanguage.of(exchange))).map(ResponseEntity::ok).subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping("/plans")
    public Mono<ResponseEntity<List<PlanAbonnementV1>>> listPlans(
            ServerWebExchange exchange,
            @RequestParam(required = false) String typePlan
    ) {
        Messages.Lang lang = RequestLanguage.of(exchange);
        return Mono.fromCallable(() -> v1_plans_catalog.listActive(typePlan).stream()
                        .map(plan -> plan.localized(lang)).toList())
                .map(ResponseEntity::ok)
                .subscribeOn(Schedulers.boundedElastic());
    }
}
