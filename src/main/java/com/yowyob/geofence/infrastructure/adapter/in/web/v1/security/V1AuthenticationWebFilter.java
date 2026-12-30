package com.yowyob.geofence.infrastructure.adapter.in.web.v1.security;

import com.yowyob.geofence.application.service.V1SystemSettingsService;
import com.yowyob.geofence.domain.exception.MaintenanceModeException;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import java.util.UUID;
import com.yowyob.geofence.application.service.ApiUsageCounter;
import com.yowyob.geofence.application.service.V1JwtRevocationService;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformApiKey;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.PlatformApiKeyPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;
import io.jsonwebtoken.JwtException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnBean;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import org.springframework.web.server.WebFilter;
import org.springframework.web.server.WebFilterChain;
import reactor.core.publisher.Mono;

import java.time.Instant;

/**
 * Validates JWT Bearer tokens or Platform API keys on protected {@code /v1} routes.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
@Order(-100)
@ConditionalOnBean(JwtTokenProvider.class)
public class V1AuthenticationWebFilter implements WebFilter {

    private static final String AUTH_ATTRIBUTE = "v1Authentication";
    private static final com.fasterxml.jackson.databind.ObjectMapper JSON =
            new com.fasterxml.jackson.databind.ObjectMapper();

    private final JwtTokenProvider jwt_token_provider;
    private final V1JwtRevocationService v1_jwt_revocation_service;
    private final PlatformApiKeyPersistencePort api_key_persistence_port;
    private final PlatformPersistencePort platform_persistence_port;
    private final ApiUsageCounter api_usage_counter;
    private final UserPersistencePort user_persistence_port;
    private final V1SystemSettingsService v1_system_settings_service;

    public V1AuthenticationWebFilter(
            JwtTokenProvider jwt_token_provider,
            V1JwtRevocationService v1_jwt_revocation_service,
            PlatformApiKeyPersistencePort api_key_persistence_port,
            PlatformPersistencePort platform_persistence_port,
            ApiUsageCounter api_usage_counter,
            UserPersistencePort user_persistence_port,
            V1SystemSettingsService v1_system_settings_service
    ) {
        this.jwt_token_provider = jwt_token_provider;
        this.v1_jwt_revocation_service = v1_jwt_revocation_service;
        this.api_key_persistence_port = api_key_persistence_port;
        this.platform_persistence_port = platform_persistence_port;
        this.api_usage_counter = api_usage_counter;
        this.user_persistence_port = user_persistence_port;
        this.v1_system_settings_service = v1_system_settings_service;
    }

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, WebFilterChain chain) {
        if ("OPTIONS".equals(exchange.getRequest().getMethod().name())) {
            return chain.filter(exchange);
        }

        String path = exchange.getRequest().getPath().value();
        if (!path.startsWith("/v1")) {
            return chain.filter(exchange);
        }
        if (isPublicPath(path, exchange.getRequest().getMethod().name())) {
            return chain.filter(exchange);
        }

        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        String customApiKeyHeader = exchange.getRequest().getHeaders().getFirst("X-Platform-Api-Key");

        String apiKeyCandidate = null;
        if (customApiKeyHeader != null && customApiKeyHeader.startsWith("gf_org_")) {
            apiKeyCandidate = customApiKeyHeader.trim();
        } else if (authorization != null) {
            if (authorization.startsWith("Bearer gf_org_")) {
                apiKeyCandidate = authorization.substring(7).trim();
            } else if (authorization.startsWith("gf_org_")) {
                apiKeyCandidate = authorization.trim();
            }
        }

        if (apiKeyCandidate != null) {
            return processApiKey(apiKeyCandidate, exchange, chain);
        }

        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT ou Clé API requis."));
        }

        String token = authorization.substring(7).trim();
        try {
            var claims = jwt_token_provider.parseClaims(token);
            UUID user_id = jwt_token_provider.extractUserId(claims);
            if (v1_jwt_revocation_service.isRevoked(
                    user_id, jwt_token_provider.extractTokenId(claims), claims.getIssuedAt().toInstant())) {
                return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT révoqué."));
            }
            // Une suspension prend effet tout de suite, sans attendre l'expiration du jeton.
            if (user_persistence_port.findById(user_id).filter(u -> u.isActive() && !u.isSuspended()).isEmpty()) {
                return writeError(exchange, HttpStatus.UNAUTHORIZED, "ACCOUNT_DISABLED", "Compte suspendu ou désactivé.");
            }
            if (jwt_token_provider.extractDomainRole(claims) != UserRole.SUPER_ADMIN
                    && !path.equals("/v1/auth/logout")) {
                v1_system_settings_service.requireNotInMaintenance(prefersEnglish(exchange));
            }
            V1Authentication authentication = new V1Authentication(
                    user_id,
                    jwt_token_provider.extractDomainRole(claims),
                    jwt_token_provider.extractPlatformId(claims),
                    token
            );
            exchange.getAttributes().put(AUTH_ATTRIBUTE, authentication);
            // P10 : alimente appelsApiAujourdhui dans GET /v1/abonnement.
            api_usage_counter.record(authentication.user_id());
            return chain.filter(exchange);
        } catch (MaintenanceModeException exception) {
            return writeError(exchange, HttpStatus.SERVICE_UNAVAILABLE, "MAINTENANCE", exception.getMessage());
        } catch (JwtException exception) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT invalide ou expiré."));
        }
    }

    private Mono<Void> processApiKey(String apiKey, ServerWebExchange exchange, WebFilterChain chain) {
        return Mono.defer(() -> {
            var keyOpt = api_key_persistence_port.findByApiKey(apiKey);
            if (keyOpt.isEmpty()) {
                return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Clé API invalide."));
            }
            PlatformApiKey key = keyOpt.get();
            if (!key.isActive() || (key.expire_at() != null && key.expire_at().isBefore(Instant.now()))) {
                return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Clé API inactive ou expirée."));
            }
            var platformOpt = platform_persistence_port.findById(key.platform_id());
            if (platformOpt.isEmpty()) {
                return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Plateforme introuvable."));
            }
            Platform platform = platformOpt.get();
            if (!platform.isActive()) {
                return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Plateforme inactive."));
            }

            V1Authentication authentication = new V1Authentication(
                    platform.developer_id(),
                    UserRole.DEVELOPER,
                    platform.id(),
                    null   // API-key flow: no user JWT to relay
            );
            exchange.getAttributes().put(AUTH_ATTRIBUTE, authentication);
            // P10 : les appels par clé API plateforme comptent aussi dans appelsApiAujourdhui.
            api_usage_counter.record(authentication.user_id());
            return chain.filter(exchange);
        });
    }

    /**
     * Les erreurs levées dans un filtre n'atteignent pas {@code GlobalExceptionHandler} : la
     * réponse est écrite ici, au même format, pour que le client puisse afficher le message.
     */
    private static Mono<Void> writeError(ServerWebExchange exchange, HttpStatus status, String code, String message) {
        byte[] body;
        try {
            body = JSON.writeValueAsBytes(java.util.Map.of(
                    "message", RequestLanguage.translate(exchange, message), "code", code, "statut", status.value(), "details", java.util.Map.of()));
        } catch (com.fasterxml.jackson.core.JsonProcessingException exception) {
            return Mono.error(exception);
        }
        var response = exchange.getResponse();
        response.setStatusCode(status);
        response.getHeaders().setContentType(org.springframework.http.MediaType.APPLICATION_JSON);
        return response.writeWith(Mono.just(response.bufferFactory().wrap(body)));
    }

    /** Langue du navigateur ; le français est la langue par défaut. */
    public static boolean prefersEnglish(ServerWebExchange exchange) {
        String accepted = exchange.getRequest().getHeaders().getFirst(HttpHeaders.ACCEPT_LANGUAGE);
        return accepted != null && accepted.toLowerCase(java.util.Locale.ROOT).startsWith("en");
    }

    public static V1Authentication requireAuthentication(ServerWebExchange exchange) {
        V1Authentication authentication = exchange.getAttribute(AUTH_ATTRIBUTE);
        if (authentication == null) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT requis.");
        }
        return authentication;
    }

    private static boolean isPublicPath(String path, String method) {
        if ("POST".equals(method) && path.equals("/v1/auth/login")) {
            return true;
        }
        if ("POST".equals(method) && path.equals("/v1/auth/register")) {
            return true;
        }
        if ("POST".equals(method) && path.equals("/v1/auth/verify-email")) {
            return true;
        }
        if ("POST".equals(method) && path.equals("/v1/auth/resend-verification")) {
            return true;
        }
        if ("POST".equals(method) && path.equals("/v1/auth/mot-de-passe-oublie")) {
            return true;
        }
        if ("POST".equals(method) && path.equals("/v1/auth/reinitialiser-mot-de-passe")) {
            return true;
        }
        if ("GET".equals(method) && path.equals("/v1/plans")) {
            return true;
        }
        if ("POST".equals(method) && path.equals("/v1/auth/refresh")) {
            return true;
        }
        // L8 : the pairing token IS the capability. The mobile app has no
        // credentials before pairing, so this route must stay anonymous. The
        // token is 32 random bytes, always expires and is revocable.
        // The random token in the address authenticates the sensor manufacturer.
        if ("POST".equals(method) && path.matches("/v1/capteurs/reception/[A-Za-z0-9_-]+")) {
            return true;
        }
        if ("GET".equals(method) && path.matches("/v1/config-mobile/[A-Za-z0-9_-]+")) {
            return true;
        }
        if ("POST".equals(method) && path.matches("/v1/mesures/[0-9a-fA-F-]{36}")) {
            return true;
        }
        if ("POST".equals(method) && path.matches("/v1/mesures/[0-9a-fA-F-]{36}/lot")) {
            return true;
        }
        return "GET".equals(method) && path.matches("/v1/mesures/[0-9a-fA-F-]{36}/ping");
    }
}
