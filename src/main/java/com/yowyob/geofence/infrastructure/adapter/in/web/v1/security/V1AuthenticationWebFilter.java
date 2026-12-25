package com.yowyob.geofence.infrastructure.adapter.in.web.v1.security;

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

    private final JwtTokenProvider jwt_token_provider;
    private final V1JwtRevocationService v1_jwt_revocation_service;
    private final PlatformApiKeyPersistencePort api_key_persistence_port;
    private final PlatformPersistencePort platform_persistence_port;
    private final ApiUsageCounter api_usage_counter;

    public V1AuthenticationWebFilter(
            JwtTokenProvider jwt_token_provider,
            V1JwtRevocationService v1_jwt_revocation_service,
            PlatformApiKeyPersistencePort api_key_persistence_port,
            PlatformPersistencePort platform_persistence_port,
            ApiUsageCounter api_usage_counter
    ) {
        this.jwt_token_provider = jwt_token_provider;
        this.v1_jwt_revocation_service = v1_jwt_revocation_service;
        this.api_key_persistence_port = api_key_persistence_port;
        this.platform_persistence_port = platform_persistence_port;
        this.api_usage_counter = api_usage_counter;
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
            if (v1_jwt_revocation_service.isRevoked(jwt_token_provider.extractTokenId(claims))) {
                return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT révoqué."));
            }
            V1Authentication authentication = new V1Authentication(
                    jwt_token_provider.extractUserId(claims),
                    jwt_token_provider.extractDomainRole(claims),
                    jwt_token_provider.extractPlatformId(claims),
                    token
            );
            exchange.getAttributes().put(AUTH_ATTRIBUTE, authentication);
            // P10 : alimente appelsApiAujourdhui dans GET /v1/abonnement.
            api_usage_counter.record(authentication.user_id());
            return chain.filter(exchange);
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
        if ("POST".equals(method) && path.equals("/v1/auth/admin-access")) {
            return true;
        }
        if ("POST".equals(method) && path.equals("/v1/admin/magic-link")) {
            return true;
        }
        if ("DELETE".equals(method) && path.equals("/v1/admin/magic-link")) {
            return true;
        }
        // L8 : the pairing token IS the capability. The mobile app has no
        // credentials before pairing, so this route must stay anonymous. The
        // token is 32 random bytes, always expires and is revocable.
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
