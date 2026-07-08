package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1AdminMagicLinkService;
import com.yowyob.geofence.config.AdminLinkProperties;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.Map;

/**
 * Endpoints for generating and revoking SuperAdmin magic-link tokens.
 *
 * <p>Both endpoints accept either:
 * <ul>
 *   <li>A valid JWT with role {@code SUPER_ADMIN} (standard Bearer auth), or</li>
 *   <li>The {@code X-Bootstrap-Key} header matching the configured bootstrap key
 *       (for the very first link generation or emergency recovery).</li>
 * </ul>
 *
 * <p>These paths are declared as public in {@code V1AuthenticationWebFilter} so
 * authentication is handled entirely here.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-10
 */
@RestController
@RequestMapping("/v1/admin/magic-link")
public class V1AdminMagicLinkController {

    private static final String BOOTSTRAP_KEY_HEADER = "X-Bootstrap-Key";

    private final V1AdminMagicLinkService magic_link_service;
    private final AdminLinkProperties props;
    private final JwtTokenProvider jwt_token_provider;

    public V1AdminMagicLinkController(
            V1AdminMagicLinkService magic_link_service,
            AdminLinkProperties props,
            JwtTokenProvider jwt_token_provider
    ) {
        this.magic_link_service = magic_link_service;
        this.props = props;
        this.jwt_token_provider = jwt_token_provider;
    }

    /**
     * Generates a new magic link for the active SUPER_ADMIN.
     * Returns: {@code { url, expiresAt }}
     */
    @PostMapping
    public Mono<ResponseEntity<Map<String, Object>>> generate(ServerWebExchange exchange) {
        requireAdminAccess(exchange);
        V1AdminMagicLinkService.MagicLinkResult result = magic_link_service.generate();
        return Mono.just(ResponseEntity.ok(Map.of(
                "url", result.url(),
                "expiresAt", result.expiresAt().toString()
        )));
    }

    /**
     * Revokes all active magic-link nonces immediately (TTL mode only).
     * In permanent mode ({@code ttl-minutes = -1}), revocation is disabled.
     */
    @DeleteMapping
    public Mono<ResponseEntity<Void>> revoke(ServerWebExchange exchange) {
        requireAdminAccess(exchange);
        if (props.getTtlMinutes() < 0) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                    "Révocation désactivée : les liens SuperAdmin sont configurés comme permanents.");
        }
        magic_link_service.revokeAll();
        return Mono.just(ResponseEntity.noContent().build());
    }

    // -------------------------------------------------------------------------
    // Auth helper — accepts Bootstrap-Key OR JWT SUPER_ADMIN
    // -------------------------------------------------------------------------

    private void requireAdminAccess(ServerWebExchange exchange) {
        // Option 1 — Bootstrap key (no JWT needed)
        String bootstrap_key = exchange.getRequest().getHeaders().getFirst(BOOTSTRAP_KEY_HEADER);
        if (bootstrap_key != null && !bootstrap_key.isBlank()) {
            String configured = props.getBootstrapKey();
            if (configured == null || configured.isBlank()) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                        "Bootstrap key non configurée sur ce serveur.");
            }
            // Constant-time comparison to prevent timing attacks
            if (!java.security.MessageDigest.isEqual(
                    configured.getBytes(java.nio.charset.StandardCharsets.UTF_8),
                    bootstrap_key.getBytes(java.nio.charset.StandardCharsets.UTF_8))) {
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Bootstrap key invalide.");
            }
            return; // Authorized via bootstrap key
        }

        // Option 2 — JWT SUPER_ADMIN
        String authorization = exchange.getRequest().getHeaders()
                .getFirst(org.springframework.http.HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Authentification requise (JWT ou X-Bootstrap-Key).");
        }
        try {
            var claims = jwt_token_provider.parseClaims(authorization.substring(7).trim());
            UserRole role = jwt_token_provider.extractDomainRole(claims);
            if (role != UserRole.SUPER_ADMIN) {
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Accès réservé au super administrateur.");
            }
        } catch (io.jsonwebtoken.JwtException e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT invalide ou expiré.");
        }
    }
}
