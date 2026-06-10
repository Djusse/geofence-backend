package com.yowyob.geofence.infrastructure.adapter.in.web.v1.security;

import com.yowyob.geofence.application.service.V1JwtRevocationService;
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

/**
 * Validates JWT Bearer tokens on protected {@code /v1} routes.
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

    public V1AuthenticationWebFilter(
            JwtTokenProvider jwt_token_provider,
            V1JwtRevocationService v1_jwt_revocation_service
    ) {
        this.jwt_token_provider = jwt_token_provider;
        this.v1_jwt_revocation_service = v1_jwt_revocation_service;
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
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT requis."));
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
                    jwt_token_provider.extractPlatformId(claims)
            );
            exchange.getAttributes().put(AUTH_ATTRIBUTE, authentication);
            return chain.filter(exchange);
        } catch (JwtException exception) {
            return Mono.error(new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT invalide ou expiré."));
        }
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
        if ("POST".equals(method) && path.matches("/v1/mesures/[0-9a-fA-F-]{36}")) {
            return true;
        }
        if ("POST".equals(method) && path.matches("/v1/mesures/[0-9a-fA-F-]{36}/lot")) {
            return true;
        }
        return "GET".equals(method) && path.matches("/v1/mesures/[0-9a-fA-F-]{36}/ping");
    }
}
