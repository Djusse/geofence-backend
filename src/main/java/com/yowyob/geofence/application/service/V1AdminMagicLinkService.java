package com.yowyob.geofence.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.config.AdminLinkProperties;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponseAuthentificationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.UtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Generates and validates SuperAdmin magic-link tokens.
 *
 * <p>Token format: {@code payload.signature}<br>
 * {@code payload}   = base64url(JSON{"u":"<userId>","n":"<nonce>","e":<epochSeconds>})<br>
 * {@code signature} = lowercase hex HMAC-SHA256(secret, payload)<br>
 *
 * <p>Nonces are stored in Redis with a sliding TTL (Option C): each successful
 * validation resets the TTL, so the link stays valid as long as the admin
 * uses it at least once per {@code ttlMinutes}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-10
 */
@Service
public class V1AdminMagicLinkService {

    private static final Logger LOG = LoggerFactory.getLogger(V1AdminMagicLinkService.class);
    private static final String HMAC_ALGO = "HmacSHA256";
    private static final String NONCE_KEY_PREFIX = "geofence:admin:nonce:";

    private final AdminLinkProperties props;
    private final StringRedisTemplate redis;
    private final UserPersistencePort users;
    private final JwtTokenProvider jwt_token_provider;
    private final ObjectMapper object_mapper = new ObjectMapper();
    private final SecureRandom secure_random = new SecureRandom();

    public V1AdminMagicLinkService(
            AdminLinkProperties props,
            StringRedisTemplate redis,
            UserPersistencePort users,
            JwtTokenProvider jwt_token_provider
    ) {
        this.props = props;
        this.redis = redis;
        this.users = users;
        this.jwt_token_provider = jwt_token_provider;
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Generates a signed magic link for the active SUPER_ADMIN.
     *
     * @return a record containing the full URL and its expiry timestamp
     */
    public MagicLinkResult generate() {
        UserAccount admin = findActiveSuperAdmin();

        // 32-byte random nonce
        byte[] nonce_bytes = new byte[32];
        secure_random.nextBytes(nonce_bytes);
        String nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(nonce_bytes);

        boolean permanent = props.getTtlMinutes() < 0;

        // exp = far future for permanent links, otherwise sliding TTL
        long exp = permanent
                ? Instant.parse("2999-12-31T23:59:59Z").getEpochSecond()
                : Instant.now().plusSeconds(props.getTtlMinutes() * 60L).getEpochSecond();

        String payload = buildPayload(admin.id(), nonce, exp);
        String signature = sign(payload);
        String token = payload + "." + signature;

        // Store nonce → userId: no TTL for permanent links, sliding TTL otherwise
        if (permanent) {
            redis.opsForValue().set(NONCE_KEY_PREFIX + nonce, admin.id().toString());
        } else {
            redis.opsForValue().set(
                    NONCE_KEY_PREFIX + nonce,
                    admin.id().toString(),
                    Duration.ofMinutes(props.getTtlMinutes())
            );
        }

        String url = props.getFrontendUrl().stripTrailing() + "/admin-access?token=" + token;
        Instant expires_at = permanent ? Instant.parse("2999-12-31T23:59:59Z")
                : Instant.now().plusSeconds(props.getTtlMinutes() * 60L);

        LOG.info("Magic link generated for super-admin {} ({}, expires {})",
                admin.id(), permanent ? "PERMANENT" : "TTL=" + props.getTtlMinutes() + "min", expires_at);
        return new MagicLinkResult(url, expires_at);
    }

    /**
     * Validates a magic-link token, renews the sliding TTL and returns a JWT session.
     *
     * @param token      the full token string (payload.signature)
     * @param ip         caller IP address for audit (nullable)
     * @param user_agent caller user-agent for audit (nullable)
     * @return a standard auth response containing the JWT
     */
    public ReponseAuthentificationV1 validate(String token, String ip, String user_agent) {
        if (token == null || token.isBlank()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token manquant.");
        }

        int dot = token.lastIndexOf('.');
        if (dot <= 0 || dot == token.length() - 1) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token invalide.");
        }

        String payload = token.substring(0, dot);
        String received_signature = token.substring(dot + 1);

        // Constant-time HMAC comparison
        String expected_signature = sign(payload);
        if (!MessageDigest.isEqual(
                expected_signature.getBytes(StandardCharsets.UTF_8),
                received_signature.getBytes(StandardCharsets.UTF_8))) {
            LOG.warn("Magic link validation failed: invalid signature (ip={})", ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token invalide.");
        }

        // Decode and parse payload
        TokenPayload parsed = decodePayload(payload);

        // Check expiry from token (secondary guard — Redis TTL is primary)
        // For permanent links (ttlMinutes < 0), exp is set to year 2999 — effectively never expires
        if (Instant.now().getEpochSecond() > parsed.exp()) {
            LOG.warn("Magic link validation failed: token expired (nonce={}, ip={})", parsed.nonce(), ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Lien expiré.");
        }

        // Check nonce in Redis
        String stored_user_id = redis.opsForValue().get(NONCE_KEY_PREFIX + parsed.nonce());
        if (stored_user_id == null) {
            LOG.warn("Magic link validation failed: nonce not found in Redis (ip={})", ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Lien expiré ou déjà révoqué.");
        }

        // Verify userId consistency
        if (!stored_user_id.equals(parsed.userId().toString())) {
            LOG.warn("Magic link validation failed: userId mismatch (ip={})", ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token invalide.");
        }

        // Option C — sliding TTL: renew the nonce on each successful use (no TTL for permanent links)
        if (props.getTtlMinutes() < 0) {
            redis.opsForValue().set(NONCE_KEY_PREFIX + parsed.nonce(), stored_user_id);
        } else {
            redis.opsForValue().set(
                    NONCE_KEY_PREFIX + parsed.nonce(),
                    stored_user_id,
                    Duration.ofMinutes(props.getTtlMinutes())
            );
        }

        // Load user and verify still active
        UserAccount admin = users.findById(parsed.userId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte introuvable."));

        if (!admin.isActive()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte désactivé.");
        }

        String jwt = jwt_token_provider.createToken(admin.id(), admin.role(), null);
        UtilisateurV1 utilisateur = V1Mapper.toUtilisateur(admin, null);

        LOG.info("Super-admin {} authenticated via magic link (ip={}, ua={})", admin.id(), ip, user_agent);
        return new ReponseAuthentificationV1(utilisateur, jwt, jwt_token_provider.tokenExpirationInstant());
    }

    /**
     * Revokes all active magic-link nonces for the SUPER_ADMIN.
     */
    public void revokeAll() {
        Set<String> keys = redis.keys(NONCE_KEY_PREFIX + "*");
        if (keys != null && !keys.isEmpty()) {
            redis.delete(keys);
            LOG.info("Revoked {} admin magic-link nonce(s)", keys.size());
        }
    }

    // -------------------------------------------------------------------------
    // Helpers
    // -------------------------------------------------------------------------

    private UserAccount findActiveSuperAdmin() {
        return users.findAllByRole(UserRole.SUPER_ADMIN).stream()
                .filter(UserAccount::isActive)
                .findFirst()
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Aucun super administrateur actif trouvé."));
    }

    private String buildPayload(UUID user_id, String nonce, long exp) {
        try {
            String json = object_mapper.writeValueAsString(
                    Map.of("u", user_id.toString(), "n", nonce, "e", exp)
            );
            return Base64.getUrlEncoder().withoutPadding()
                    .encodeToString(json.getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            throw new IllegalStateException("Failed to build magic link payload", e);
        }
    }

    @SuppressWarnings("unchecked")
    private TokenPayload decodePayload(String payload) {
        try {
            byte[] json_bytes = Base64.getUrlDecoder().decode(payload);
            Map<String, Object> map = object_mapper.readValue(json_bytes, Map.class);
            UUID user_id = UUID.fromString((String) map.get("u"));
            String nonce = (String) map.get("n");
            long exp = ((Number) map.get("e")).longValue();
            return new TokenPayload(user_id, nonce, exp);
        } catch (Exception e) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token invalide.");
        }
    }

    private String sign(String payload) {
        try {
            Mac mac = Mac.getInstance(HMAC_ALGO);
            mac.init(new SecretKeySpec(
                    props.getSecret().getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
            byte[] digest = mac.doFinal(payload.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(digest.length * 2);
            for (byte b : digest) hex.append(String.format("%02x", b));
            return hex.toString();
        } catch (Exception e) {
            throw new IllegalStateException("HMAC signing failed", e);
        }
    }

    // -------------------------------------------------------------------------
    // Inner types
    // -------------------------------------------------------------------------

    public record MagicLinkResult(String url, Instant expiresAt) {}

    private record TokenPayload(UUID userId, String nonce, long exp) {}
}
