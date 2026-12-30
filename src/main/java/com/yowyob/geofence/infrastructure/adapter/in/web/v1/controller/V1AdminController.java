package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.RequestLanguage;
import com.yowyob.geofence.application.service.SuperAdminInitializer;
import com.yowyob.geofence.application.service.V1ChiffreAffairesService;
import com.yowyob.geofence.application.service.V1AdminQueryService;
import com.yowyob.geofence.application.service.V1DashboardQueryService;
import com.yowyob.geofence.application.service.V1PlatformStatsService;
import com.yowyob.geofence.application.service.V1PlansCatalog;
import com.yowyob.geofence.application.service.V1SystemAlertService;
import com.yowyob.geofence.application.service.V1SystemSettingsService;
import com.yowyob.geofence.domain.port.in.ManageAdminUsersUseCase;
import com.yowyob.geofence.domain.port.in.UpdatePlatformUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AlerteSystemeV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ChiffreAffairesV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.InscriptionRecenteV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.CompteParticulierV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ComptePlateformeV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ParametresSystemeV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlanAbonnementV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesGlobalesV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1RoleSupport;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * SuperAdmin endpoints under {@code /v1/admin}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/admin")
public class V1AdminController {

    private final V1AdminQueryService v1_admin_query_service;
    private final ManageAdminUsersUseCase manage_admin_users_use_case;
    private final UpdatePlatformUseCase update_platform_use_case;
    private final V1PlatformStatsService v1_platform_stats_service;
    private final V1PlansCatalog v1_plans_catalog;
    private final V1SystemSettingsService v1_system_settings_service;
    private final V1SystemAlertService v1_system_alert_service;
    private final V1ChiffreAffairesService v1_chiffre_affaires_service;
    private final V1DashboardQueryService v1_dashboard_query_service;
    private final SuperAdminInitializer super_admin_initializer;

    public V1AdminController(
            V1AdminQueryService v1_admin_query_service,
            ManageAdminUsersUseCase manage_admin_users_use_case,
            UpdatePlatformUseCase update_platform_use_case,
            V1PlatformStatsService v1_platform_stats_service,
            V1PlansCatalog v1_plans_catalog,
            V1SystemSettingsService v1_system_settings_service,
            V1SystemAlertService v1_system_alert_service,
            V1ChiffreAffairesService v1_chiffre_affaires_service,
            V1DashboardQueryService v1_dashboard_query_service,
            SuperAdminInitializer super_admin_initializer
    ) {
        this.v1_admin_query_service = v1_admin_query_service;
        this.manage_admin_users_use_case = manage_admin_users_use_case;
        this.update_platform_use_case = update_platform_use_case;
        this.v1_platform_stats_service = v1_platform_stats_service;
        this.v1_plans_catalog = v1_plans_catalog;
        this.v1_system_settings_service = v1_system_settings_service;
        this.v1_system_alert_service = v1_system_alert_service;
        this.v1_chiffre_affaires_service = v1_chiffre_affaires_service;
        this.v1_dashboard_query_service = v1_dashboard_query_service;
        this.super_admin_initializer = super_admin_initializer;
    }

    @GetMapping("/plateformes")
    public Mono<ResponseEntity<List<ComptePlateformeV1>>> listPlateformes(ServerWebExchange exchange) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_admin_query_service.listPlateformes()));
    }

    @GetMapping("/particuliers")
    public Mono<ResponseEntity<List<CompteParticulierV1>>> listParticuliers(ServerWebExchange exchange) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_admin_query_service.listParticuliers()));
    }

    @PostMapping("/plateformes/{id}/suspendre")
    public Mono<ResponseEntity<ComptePlateformeV1>> suspendPlateforme(
            ServerWebExchange exchange,
            @PathVariable UUID id,
            @RequestBody Map<String, Object> body
    ) {
        requireSuperAdmin(exchange);
        UUID developer_id = v1_admin_query_service.developerIdForPlatform(id);
        manage_admin_users_use_case.suspendUser(developer_id, (String) body.get("raison"));
        return Mono.just(ResponseEntity.ok(v1_admin_query_service.toComptePlateforme(
                update_platform_use_case.deactivatePlatform(id)
        )));
    }

    @PostMapping("/plateformes/{id}/reactiver")
    public Mono<ResponseEntity<ComptePlateformeV1>> reactivatePlateforme(
            ServerWebExchange exchange,
            @PathVariable UUID id
    ) {
        requireSuperAdmin(exchange);
        UUID developer_id = v1_admin_query_service.developerIdForPlatform(id);
        manage_admin_users_use_case.reactivateUser(developer_id);
        return Mono.just(ResponseEntity.ok(v1_admin_query_service.toComptePlateforme(
                update_platform_use_case.activatePlatform(id)
        )));
    }

    @PostMapping("/particuliers/{id}/suspendre")
    public Mono<ResponseEntity<CompteParticulierV1>> suspendParticulier(
            ServerWebExchange exchange,
            @PathVariable UUID id,
            @RequestBody Map<String, Object> body
    ) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_admin_query_service.toCompteParticulier(
                manage_admin_users_use_case.suspendUser(id, (String) body.get("raison"))
        )));
    }

    @PostMapping("/particuliers/{id}/reactiver")
    public Mono<ResponseEntity<CompteParticulierV1>> reactivateParticulier(
            ServerWebExchange exchange,
            @PathVariable UUID id
    ) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_admin_query_service.toCompteParticulier(
                manage_admin_users_use_case.reactivateUser(id)
        )));
    }

    @GetMapping("/alertes-systeme")
    public Mono<ResponseEntity<List<AlerteSystemeV1>>> listSystemAlerts(ServerWebExchange exchange) {
        requireSuperAdmin(exchange);
        Messages.Lang lang = RequestLanguage.of(exchange);
        return Mono.just(ResponseEntity.ok(v1_system_alert_service.listAndEvaluate().stream()
                .map(alert -> new AlerteSystemeV1(alert.id(), alert.type(), Messages.translate(alert.message(), lang),
                        alert.cible(), alert.statut(), alert.createdAt()))
                .toList()));
    }

    @GetMapping("/statistiques")
    public Mono<ResponseEntity<StatistiquesGlobalesV1>> globalStats(ServerWebExchange exchange) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_platform_stats_service.computeGlobalStats()));
    }

    @GetMapping("/inscriptions-recentes")
    public Mono<ResponseEntity<List<InscriptionRecenteV1>>> recentRegistrations(
            ServerWebExchange exchange,
            @RequestParam(required = false) Integer limite
    ) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_dashboard_query_service.listRecentRegistrations(limite)));
    }

    @GetMapping("/chiffre-affaires")
    public Mono<ResponseEntity<ChiffreAffairesV1>> revenue(ServerWebExchange exchange) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_chiffre_affaires_service.computeRevenue()));
    }

    @GetMapping("/plans")
    public Mono<ResponseEntity<List<PlanAbonnementV1>>> listPlans(ServerWebExchange exchange) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_plans_catalog.listAll()));
    }

    @PostMapping("/plans")
    public Mono<ResponseEntity<PlanAbonnementV1>> createPlan(
            ServerWebExchange exchange,
            @RequestBody PlanAbonnementV1 body
    ) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.status(HttpStatus.CREATED).body(v1_plans_catalog.create(body)));
    }

    @PutMapping("/plans/{planId}")
    public Mono<ResponseEntity<PlanAbonnementV1>> updatePlan(
            ServerWebExchange exchange,
            @PathVariable String planId,
            @RequestBody PlanAbonnementV1 body
    ) {
        requireSuperAdmin(exchange);
        PlanAbonnementV1 updated = new PlanAbonnementV1(
                planId, body.nom(), body.description(), body.prix(), body.devise(),
                body.periodeFacturation(), body.typePlan(), body.limites(), body.fonctionnalites(),
                body.estActif(), body.estRecommande(), body.createdAt(), Instant.now()
        );
        return Mono.just(ResponseEntity.ok(v1_plans_catalog.update(planId, updated)));
    }

    @DeleteMapping("/plans/{planId}")
    public Mono<ResponseEntity<Void>> deletePlan(
            ServerWebExchange exchange,
            @PathVariable String planId
    ) {
        requireSuperAdmin(exchange);
        v1_plans_catalog.delete(planId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    /** Permet à l'interface d'inviter le superAdmin à remplacer le mot de passe d'installation. */
    @GetMapping("/securite")
    public Mono<ResponseEntity<Map<String, Boolean>>> security(ServerWebExchange exchange) {
        requireSuperAdmin(exchange);
        UUID user_id = V1AuthenticationWebFilter.requireAuthentication(exchange).user_id();
        return Mono.just(ResponseEntity.ok(Map.of(
                "motDePasseParDefaut", super_admin_initializer.usesDefaultPassword(user_id)
        )));
    }

    @GetMapping("/parametres")
    public Mono<ResponseEntity<ParametresSystemeV1>> getSettings(ServerWebExchange exchange) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_system_settings_service.toV1()));
    }

    @PutMapping("/parametres")
    public Mono<ResponseEntity<ParametresSystemeV1>> updateSettings(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        requireSuperAdmin(exchange);
        return Mono.just(ResponseEntity.ok(v1_system_settings_service.updateFromMap(body)));
    }

    private static void requireSuperAdmin(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        V1RoleSupport.requireSuperAdmin(authentication);
    }
}
