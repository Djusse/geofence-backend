package com.yowyob.geofence.infrastructure.adapter.out.security;

import com.yowyob.geofence.config.JwtProperties;
import com.yowyob.geofence.domain.model.UserRole;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.ExpiredJwtException;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.security.Keys;
import org.springframework.stereotype.Component;

import javax.crypto.SecretKey;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.Date;
import java.util.UUID;

/**
 * Issues and validates JWT tokens for the {@code /v1} dashboard API.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class JwtTokenProvider {

    private final JwtProperties jwt_properties;
    private final SecretKey signing_key;

    public JwtTokenProvider(JwtProperties jwt_properties) {
        this.jwt_properties = jwt_properties;
        this.signing_key = Keys.hmacShaKeyFor(jwt_properties.getSecret().getBytes(StandardCharsets.UTF_8));
    }

    public String createToken(UUID user_id, UserRole role, UUID platform_id) {
        Instant now = Instant.now();
        Instant expires_at = now.plusSeconds(jwt_properties.getExpirationDays() * 24 * 3600);
        String token_id = UUID.randomUUID().toString();
        var builder = Jwts.builder()
                .id(token_id)
                .subject(user_id.toString())
                .claim("role", toV1Role(role))
                .issuedAt(Date.from(now))
                .expiration(Date.from(expires_at))
                .signWith(signing_key);
        if (platform_id != null) {
            builder.claim("platformId", platform_id.toString());
        }
        return builder.compact();
    }

    public Instant tokenExpirationInstant() {
        return Instant.now().plusSeconds(jwt_properties.getExpirationDays() * 24 * 3600);
    }

    public Claims parseClaims(String token) {
        return Jwts.parser()
                .verifyWith(signing_key)
                .build()
                .parseSignedClaims(token)
                .getPayload();
    }

    public Claims parseClaimsAllowExpired(String token) {
        try {
            return parseClaims(token);
        } catch (ExpiredJwtException exception) {
            Instant expired_at = exception.getClaims().getExpiration().toInstant();
            Instant grace_limit = expired_at.plusSeconds(jwt_properties.getRefreshGraceHours() * 3600);
            if (Instant.now().isAfter(grace_limit)) {
                throw exception;
            }
            return exception.getClaims();
        }
    }

    public UUID extractUserId(Claims claims) {
        return UUID.fromString(claims.getSubject());
    }

    public UserRole extractDomainRole(Claims claims) {
        String v1_role = claims.get("role", String.class);
        return fromV1Role(v1_role);
    }

    public UUID extractPlatformId(Claims claims) {
        String platform_id = claims.get("platformId", String.class);
        return platform_id == null || platform_id.isBlank() ? null : UUID.fromString(platform_id);
    }

    public String extractTokenId(Claims claims) {
        return claims.getId();
    }

    public Instant extractExpiration(Claims claims) {
        return claims.getExpiration().toInstant();
    }

    public static String toV1Role(UserRole role) {
        return switch (role) {
            case SUPER_ADMIN -> "SUPERADMIN";
            case DEVELOPER -> "PLATEFORME_ADMIN";
            case INDIVIDUAL -> "PARTICULIER";
        };
    }

    public static UserRole fromV1Role(String v1_role) {
        return switch (v1_role) {
            case "SUPERADMIN" -> UserRole.SUPER_ADMIN;
            case "PLATEFORME_ADMIN" -> UserRole.DEVELOPER;
            case "PARTICULIER" -> UserRole.INDIVIDUAL;
            default -> throw new IllegalArgumentException("Unknown V1 role: " + v1_role);
        };
    }
}
