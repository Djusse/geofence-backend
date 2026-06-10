package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.application.service.ObjectTemplateService;
import com.yowyob.geofence.application.service.V1DashboardQueryService;
import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.application.service.V1PlatformStatsService;
import com.yowyob.geofence.application.service.V1PlansCatalog;
import com.yowyob.geofence.application.service.V1WebhookExtendedSettings;
import com.yowyob.geofence.domain.model.ObjectTemplate;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformApiKey;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.domain.model.WebhookDelivery;
import com.yowyob.geofence.domain.port.in.GetPlatformUseCase;
import com.yowyob.geofence.domain.port.in.ManageObjectTemplateUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformApiKeyUseCase;
import com.yowyob.geofence.domain.port.in.ManageWebhookUseCase;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.port.out.WebhookDeliveryPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AppareilInactifV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.CleApiPlateformeV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ConfigurationWebhookEtendueV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LivraisonWebhookV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ModeleObjetV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlateformeV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesOrganisationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1RoleSupport;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Platform admin endpoints for {@code PLATEFORME_ADMIN} users.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/plateforme")
public class V1PlateformeController {

    private final V1PlatformContextService v1_platform_context_service;
    private final GetPlatformUseCase get_platform_use_case;
    private final UserPersistencePort user_persistence_port;
    private final V1PlansCatalog v1_plans_catalog;
    private final ManageObjectTemplateUseCase manage_object_template_use_case;
    private final ObjectTemplateService object_template_service;
    private final ManagePlatformApiKeyUseCase manage_platform_api_key_use_case;
    private final ManageWebhookUseCase manage_webhook_use_case;
    private final V1WebhookExtendedSettings v1_webhook_extended_settings;
    private final V1PlatformStatsService v1_platform_stats_service;
    private final V1DashboardQueryService v1_dashboard_query_service;
    private final WebhookDeliveryPersistencePort webhook_delivery_persistence_port;
    private final ObjectMapper object_mapper = new ObjectMapper();

    public V1PlateformeController(
            V1PlatformContextService v1_platform_context_service,
            GetPlatformUseCase get_platform_use_case,
            UserPersistencePort user_persistence_port,
            V1PlansCatalog v1_plans_catalog,
            ManageObjectTemplateUseCase manage_object_template_use_case,
            ObjectTemplateService object_template_service,
            ManagePlatformApiKeyUseCase manage_platform_api_key_use_case,
            ManageWebhookUseCase manage_webhook_use_case,
            V1WebhookExtendedSettings v1_webhook_extended_settings,
            V1PlatformStatsService v1_platform_stats_service,
            V1DashboardQueryService v1_dashboard_query_service,
            WebhookDeliveryPersistencePort webhook_delivery_persistence_port
    ) {
        this.v1_platform_context_service = v1_platform_context_service;
        this.get_platform_use_case = get_platform_use_case;
        this.user_persistence_port = user_persistence_port;
        this.v1_plans_catalog = v1_plans_catalog;
        this.manage_object_template_use_case = manage_object_template_use_case;
        this.object_template_service = object_template_service;
        this.manage_platform_api_key_use_case = manage_platform_api_key_use_case;
        this.manage_webhook_use_case = manage_webhook_use_case;
        this.v1_webhook_extended_settings = v1_webhook_extended_settings;
        this.v1_platform_stats_service = v1_platform_stats_service;
        this.v1_dashboard_query_service = v1_dashboard_query_service;
        this.webhook_delivery_persistence_port = webhook_delivery_persistence_port;
    }

    @GetMapping
    public Mono<ResponseEntity<PlateformeV1>> getPlateforme(ServerWebExchange exchange) {
        Platform platform = requirePlatform(exchange);
        UserAccount developer = user_persistence_port.findById(platform.developer_id()).orElseThrow();
        String plan_id = v1_plans_catalog.defaultForPlateforme().id();
        return Mono.just(ResponseEntity.ok(new PlateformeV1(
                platform.id(),
                platform.name(),
                platform.description(),
                developer.email(),
                plan_id,
                platform.isActive(),
                platform.created_at(),
                platform.updated_at()
        )));
    }

    @GetMapping("/statistiques")
    public Mono<ResponseEntity<StatistiquesOrganisationV1>> stats(ServerWebExchange exchange) {
        UUID platform_id = requirePlatform(exchange).id();
        return Mono.just(ResponseEntity.ok(v1_platform_stats_service.computeOrganisationStats(platform_id)));
    }

    @GetMapping("/appareils-inactifs")
    public Mono<ResponseEntity<List<AppareilInactifV1>>> listInactiveDevices(
            ServerWebExchange exchange,
            @RequestParam(required = false) Integer limite
    ) {
        UUID platform_id = requirePlatform(exchange).id();
        return Mono.just(ResponseEntity.ok(
                v1_dashboard_query_service.listInactiveDevices(platform_id, limite)
        ));
    }

    @GetMapping("/templates")
    public Mono<ResponseEntity<List<ModeleObjetV1>>> listTemplates(ServerWebExchange exchange) {
        UUID platform_id = requirePlatform(exchange).id();
        List<ModeleObjetV1> templates = manage_object_template_use_case.listByPlatform(platform_id).stream()
                .map(this::toModeleObjet)
                .toList();
        return Mono.just(ResponseEntity.ok(templates));
    }

    @PostMapping("/templates")
    public Mono<ResponseEntity<ModeleObjetV1>> createTemplate(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        UUID platform_id = requirePlatform(exchange).id();
        String json = object_template_service.serializeParameterTypes(body.get("typesParametres"));
        ObjectTemplate template = manage_object_template_use_case.create(
                platform_id,
                (String) body.get("nom"),
                (String) body.get("description"),
                json
        );
        return Mono.just(ResponseEntity.status(HttpStatus.CREATED).body(toModeleObjet(template)));
    }

    @PatchMapping("/templates/{templateId}")
    public Mono<ResponseEntity<ModeleObjetV1>> updateTemplate(
            ServerWebExchange exchange,
            @PathVariable UUID templateId,
            @RequestBody Map<String, Object> body
    ) {
        UUID platform_id = requirePlatform(exchange).id();
        String json = body.containsKey("typesParametres")
                ? object_template_service.serializeParameterTypes(body.get("typesParametres"))
                : null;
        ObjectTemplate template = manage_object_template_use_case.update(
                platform_id,
                templateId,
                (String) body.get("nom"),
                (String) body.get("description"),
                json
        );
        return Mono.just(ResponseEntity.ok(toModeleObjet(template)));
    }

    @DeleteMapping("/templates/{templateId}")
    public Mono<ResponseEntity<Void>> deleteTemplate(
            ServerWebExchange exchange,
            @PathVariable UUID templateId
    ) {
        UUID platform_id = requirePlatform(exchange).id();
        manage_object_template_use_case.delete(platform_id, templateId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    @GetMapping("/webhook")
    public Mono<ResponseEntity<ConfigurationWebhookEtendueV1>> getWebhook(ServerWebExchange exchange) {
        Platform platform = requirePlatform(exchange);
        return Mono.just(ResponseEntity.ok(toWebhookConfig(platform)));
    }

    @PatchMapping("/webhook")
    public Mono<ResponseEntity<ConfigurationWebhookEtendueV1>> patchWebhook(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        Platform platform = requirePlatform(exchange);
        UUID platform_id = platform.id();
        String url = (String) body.get("url");
        if (url != null && !url.isBlank()) {
            String secret = (String) body.get("secret");
            platform = manage_webhook_use_case.configureWebhook(platform_id, url, secret);
        }
        Boolean est_active = (Boolean) body.get("estActive");
        if (est_active != null) {
            platform = manage_webhook_use_case.toggleWebhook(platform_id, est_active);
        }
        Integer max_attempts = body.get("nombreTentativesMax") instanceof Number number
                ? number.intValue() : null;
        Boolean email_alert = (Boolean) body.get("alerteEmailApresEchec");
        v1_webhook_extended_settings.update(platform_id, max_attempts, email_alert);
        return Mono.just(ResponseEntity.ok(toWebhookConfig(platform)));
    }

    @PostMapping("/webhook/test")
    public Mono<ResponseEntity<Map<String, Object>>> testWebhook(ServerWebExchange exchange) {
        UUID platform_id = requirePlatform(exchange).id();
        return manage_webhook_use_case.pingWebhook(platform_id)
                .map(result -> ResponseEntity.ok(Map.of(
                        "succes", "SUCCESS".equals(result.status()),
                        "codeHttp", result.http_status(),
                        "message", result.message()
                )));
    }

    @GetMapping("/webhook/livraisons")
    public Mono<ResponseEntity<List<LivraisonWebhookV1>>> listDeliveries(ServerWebExchange exchange) {
        UUID platform_id = requirePlatform(exchange).id();
        List<LivraisonWebhookV1> deliveries = webhook_delivery_persistence_port
                .findAllByPlatformIdOrderByDeliveredAtDesc(platform_id).stream()
                .map(V1PlateformeController::toLivraisonWebhook)
                .toList();
        return Mono.just(ResponseEntity.ok(deliveries));
    }

    @GetMapping("/cles-api")
    public Mono<ResponseEntity<List<CleApiPlateformeV1>>> listApiKeys(ServerWebExchange exchange) {
        UUID platform_id = requirePlatform(exchange).id();
        List<CleApiPlateformeV1> keys = manage_platform_api_key_use_case.listByPlatform(platform_id).stream()
                .map(key -> toCleApi(key, false))
                .toList();
        return Mono.just(ResponseEntity.ok(keys));
    }

    @PostMapping("/cles-api")
    public Mono<ResponseEntity<CleApiPlateformeV1>> createApiKey(
            ServerWebExchange exchange,
            @RequestBody Map<String, String> body
    ) {
        UUID platform_id = requirePlatform(exchange).id();
        Instant expire_at = body.get("expireAt") == null ? null : Instant.parse(body.get("expireAt"));
        PlatformApiKey key = manage_platform_api_key_use_case.create(platform_id, body.get("nom"), expire_at);
        return Mono.just(ResponseEntity.status(HttpStatus.CREATED).body(toCleApi(key, true)));
    }

    @DeleteMapping("/cles-api/{keyId}")
    public Mono<ResponseEntity<Void>> revokeApiKey(
            ServerWebExchange exchange,
            @PathVariable UUID keyId
    ) {
        UUID platform_id = requirePlatform(exchange).id();
        manage_platform_api_key_use_case.revoke(platform_id, keyId);
        return Mono.just(ResponseEntity.noContent().build());
    }

    private Platform requirePlatform(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        V1RoleSupport.requireDeveloper(authentication);
        UUID platform_id = v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
        return get_platform_use_case.getPlatform(platform_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Plateforme introuvable."));
    }

    private ModeleObjetV1 toModeleObjet(ObjectTemplate template) {
        try {
            List<Object> types = object_mapper.readValue(
                    template.parameter_types_json(), new TypeReference<>() {}
            );
            return new ModeleObjetV1(
                    template.id(),
                    template.platform_id(),
                    template.name(),
                    template.description(),
                    types,
                    template.created_at(),
                    template.updated_at()
            );
        } catch (Exception exception) {
            return new ModeleObjetV1(
                    template.id(), template.platform_id(), template.name(), template.description(),
                    List.of(), template.created_at(), template.updated_at()
            );
        }
    }

    private ConfigurationWebhookEtendueV1 toWebhookConfig(Platform platform) {
        Webhook webhook = platform.webhook();
        V1WebhookExtendedSettings.Settings settings = v1_webhook_extended_settings.get(platform.id());
        return new ConfigurationWebhookEtendueV1(
                platform.id(),
                platform.id(),
                webhook == null ? null : webhook.url(),
                webhook == null ? null : maskSecret(webhook.secret()),
                webhook != null && webhook.isActive(),
                null,
                null,
                settings.nombreTentativesMax(),
                settings.alerteEmailApresEchec(),
                webhook == null ? platform.created_at() : webhook.created_at(),
                platform.updated_at()
        );
    }

    private static CleApiPlateformeV1 toCleApi(PlatformApiKey key, boolean include_full) {
        return new CleApiPlateformeV1(
                key.id(),
                key.platform_id(),
                key.name(),
                key.partial_key(),
                include_full ? key.api_key() : null,
                key.expire_at(),
                key.isActive(),
                key.created_at(),
                key.revoked_at()
        );
    }

    private static String maskSecret(String secret) {
        if (secret == null || secret.length() < 8) {
            return secret;
        }
        return secret.substring(0, 4) + "••••••••";
    }

    private static LivraisonWebhookV1 toLivraisonWebhook(WebhookDelivery delivery) {
        return new LivraisonWebhookV1(
                delivery.id(),
                delivery.platformId(),
                delivery.statut(),
                delivery.httpCode(),
                delivery.attempt(),
                delivery.maxAttempts(),
                delivery.deliveredAt(),
                delivery.errorMessage(),
                delivery.payloadType()
        );
    }
}
