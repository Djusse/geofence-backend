package com.yowyob.geofence.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.config.AdminLinkProperties;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponseAuthentificationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.UtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AdminMagicLinkNonceEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.repository.AdminMagicLinkNonceJpaRepository;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Generates and validates SuperAdmin magic-link tokens.
 *
 * <p>Token format: {@code payload.signature}<br>
 * {@code payload}   = base64url(JSON{"u":"<userId>","n":"<nonce>","e":<epochSeconds>})<br>
 * {@code signature} = lowercase hex HMAC-SHA256(secret, payload)<br>
 *
 * <h2>Persistence strategy (two-layer)</h2>
 * <ol>
 *   <li><b>PostgreSQL</b> — source of truth. Nonces are written to
 *       {@code admin_magic_link_nonces} at generation time and only
 *       marked {@code revoked=true} when explicitly revoked via the API.
 *       A restart of Redis or the backend does NOT invalidate permanent links.</li>
 *   <li><b>Redis</b> — fast read-through cache. On validation, if the nonce
 *       is not found in Redis (cold start / eviction / restart), the service
 *       falls back to PostgreSQL and re-warms the cache transparently.</li>
 * </ol>
 *
 * <p>For permanent links ({@code ttlMinutes = -1}):
 * <ul>
 *   <li>Validity is anchored on the HMAC signature and {@code exp} field in the token.</li>
 *   <li>PostgreSQL/Redis nonces are a cache for audit; if missing or revoked, a valid
 *       permanent token is auto-restored on use.</li>
 *   <li>Explicit revocation ({@code DELETE /v1/admin/magic-link}) is disabled in permanent mode.</li>
 * </ul>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-10
 */
@Service
public class V1AdminMagicLinkService {

    private static final Logger LOG = LoggerFactory.getLogger(V1AdminMagicLinkService.class);
    private static final String HMAC_ALGO = "HmacSHA256";
    private static final String NONCE_KEY_PREFIX = "geofence:admin:nonce:";
    private static final Instant PERMANENT_EXPIRY = Instant.parse("2999-12-31T23:59:59Z");
    /** Tokens with {@code exp} at or beyond this threshold are treated as permanent. */
    private static final long PERMANENT_EXP_EPOCH = PERMANENT_EXPIRY.getEpochSecond();

    private final AdminLinkProperties props;
    /**
     * Redis is an <em>optional</em> accelerator: PostgreSQL is the source of
     * truth for nonces. Using an {@link ObjectProvider} keeps the application
     * bootable when {@code geofence.cache.type=none} or when Redis is down,
     * instead of failing at startup or on the first request.
     */
    private final ObjectProvider<StringRedisTemplate> redis_provider;
    private final UserPersistencePort users;
    private final JwtTokenProvider jwt_token_provider;
    private final AdminMagicLinkNonceJpaRepository nonce_repository;
    private final ObjectMapper object_mapper = new ObjectMapper();
    private final SecureRandom secure_random = new SecureRandom();

    public V1AdminMagicLinkService(
            AdminLinkProperties props,
            ObjectProvider<StringRedisTemplate> redis_provider,
            UserPersistencePort users,
            JwtTokenProvider jwt_token_provider,
            AdminMagicLinkNonceJpaRepository nonce_repository
    ) {
        this.props = props;
        this.redis_provider = redis_provider;
        this.users = users;
        this.jwt_token_provider = jwt_token_provider;
        this.nonce_repository = nonce_repository;
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    /**
     * Generates a signed magic link for the active SUPER_ADMIN and persists the
     * nonce in PostgreSQL (source of truth) + Redis (cache).
     *
     * @return a record containing the full URL and its expiry timestamp
     */
    @Transactional
    public MagicLinkResult generate() {
        UserAccount admin = findActiveSuperAdmin();

        // 32-byte random nonce
        byte[] nonce_bytes = new byte[32];
        secure_random.nextBytes(nonce_bytes);
        String nonce = Base64.getUrlEncoder().withoutPadding().encodeToString(nonce_bytes);

        boolean permanent = props.getTtlMinutes() < 0;
        Instant expires_at = permanent
                ? PERMANENT_EXPIRY
                : Instant.now().plusSeconds(props.getTtlMinutes() * 60L);

        long exp = expires_at.getEpochSecond();
        String payload = buildPayload(admin.id(), nonce, exp);
        String signature = sign(payload);
        String token = payload + "." + signature;

        // ── 1. Persist in PostgreSQL (source of truth) ────────────────────────
        AdminMagicLinkNonceEntity entity = new AdminMagicLinkNonceEntity();
        entity.setNonce(nonce);
        entity.setUserId(admin.id());
        entity.setExpiresAt(expires_at);
        entity.setRevoked(false);
        entity.setCreatedAt(Instant.now());
        nonce_repository.save(entity);

        // ── 2. Warm up Redis cache ────────────────────────────────────────────
        warmRedisCache(nonce, admin.id().toString(), permanent);

        String url = props.getFrontendUrl().stripTrailing() + "/admin-access?token=" + token;

        LOG.info("Magic link generated for super-admin {} ({}, expires {})",
                admin.id(), permanent ? "PERMANENT" : "TTL=" + props.getTtlMinutes() + "min", expires_at);
        return new MagicLinkResult(url, expires_at);
    }

    /**
     * Validates a magic-link token and returns a JWT session.
     *
     * <p>Lookup order:
     * <ol>
     *   <li>Redis cache (fast path)</li>
     *   <li>PostgreSQL fallback — rehydrates Redis on cache miss (e.g. after a restart)</li>
     * </ol>
     *
     * @param token      the full token string (payload.signature)
     * @param ip         caller IP address for audit (nullable)
     * @param user_agent caller user-agent for audit (nullable)
     * @return a standard auth response containing the JWT
     */
    @Transactional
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
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Signature du lien invalide. Vérifiez que l'URL n'a pas été tronquée lors de la copie, "
                            + "ou que GEOFENCE_ADMIN_LINK_SECRET n'a pas changé depuis la génération.");
        }

        // Decode and parse payload
        TokenPayload parsed = decodePayload(payload);

        // Check expiry from token (secondary guard)
        // For permanent links, exp is year 2999 — effectively never expires
        if (Instant.now().getEpochSecond() > parsed.exp()) {
            LOG.warn("Magic link validation failed: token expired (nonce={}, ip={})", parsed.nonce(), ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Lien expiré.");
        }

        // ── Nonce lookup: Redis first, PostgreSQL fallback ────────────────────
        String stored_user_id = resolveNonce(parsed.nonce(), parsed.userId(), parsed.exp(), ip);

        // Verify userId consistency
        if (!stored_user_id.equals(parsed.userId().toString())) {
            LOG.warn("Magic link validation failed: userId mismatch (ip={})", ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token invalide.");
        }

        // ── Sliding TTL: renew nonce on each successful use ───────────────────
        boolean permanent = props.getTtlMinutes() < 0;
        warmRedisCache(parsed.nonce(), stored_user_id, permanent);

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
     * Marks nonces as revoked in PostgreSQL and removes them from Redis.
     */
    @Transactional
    public void revokeAll() {
        if (props.getTtlMinutes() < 0) {
            LOG.warn("Revocation ignored: admin magic links are configured as permanent (ttl-minutes=-1).");
            return;
        }

        // ── 1. Collect active nonces from PostgreSQL ──────────────────────────
        List<AdminMagicLinkNonceEntity> active = nonce_repository.findAllByRevokedFalse();

        // ── 2. Bulk-revoke in PostgreSQL ──────────────────────────────────────
        int count = nonce_repository.revokeAll();

        // ── 3. Remove from Redis (best effort; PG is authoritative) ───────────
        for (AdminMagicLinkNonceEntity entity : active) {
            redisDelete(NONCE_KEY_PREFIX + entity.getNonce());
        }

        LOG.info("Revoked {} admin magic-link nonce(s) from PostgreSQL + Redis", count);
    }

    // -------------------------------------------------------------------------
    // Private helpers
    // -------------------------------------------------------------------------

    /**
     * Resolves a nonce by checking Redis first, then falling back to PostgreSQL.
     * On a cache miss, the entry is rehydrated in Redis so subsequent calls are fast.
     *
     * @param nonce          the raw nonce string
     * @param expectedUserId user id embedded in the signed token
     * @param tokenExp       expiry epoch seconds from the signed token
     * @param ip             caller IP for logging
     * @return the stored userId string
     * @throws ResponseStatusException 401 if nonce is unknown or revoked (TTL links only)
     */
    private String resolveNonce(String nonce, UUID expectedUserId, long tokenExp, String ip) {
        if (isPermanentToken(tokenExp)) {
            return resolvePermanentNonce(nonce, expectedUserId, ip);
        }

        // ── Fast path: Redis (skipped when unavailable) ───────────────────────
        String cached = redisGet(NONCE_KEY_PREFIX + nonce);
        if (cached != null) {
            return cached;
        }

        // ── Fallback: PostgreSQL (handles Redis restarts transparently) ────────
        LOG.info("Nonce not found in Redis — falling back to PostgreSQL (ip={}). " +
                "This is normal after a Redis or backend restart.", ip);

        AdminMagicLinkNonceEntity entity = nonce_repository
                .findByNonceAndRevokedFalse(nonce)
                .orElse(null);

        if (entity == null) {
            LOG.warn("Magic link validation failed: nonce not found in PostgreSQL or already revoked (ip={})", ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Lien expiré ou déjà révoqué.");
        }

        if (!entity.getUserId().equals(expectedUserId)) {
            LOG.warn("Magic link validation failed: userId mismatch in DB (ip={})", ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token invalide.");
        }

        // Check PostgreSQL-level expiry (only relevant for TTL links, not permanent ones)
        if (Instant.now().isAfter(entity.getExpiresAt())) {
            LOG.warn("Magic link validation failed: nonce expired in DB (ip={})", ip);
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Lien expiré.");
        }

        // Rehydrate Redis cache
        String user_id_str = entity.getUserId().toString();
        warmRedisCache(nonce, user_id_str, false);
        LOG.info("Redis cache rehydrated for nonce (permanent=false).");

        return user_id_str;
    }

    /**
     * Permanent links remain valid as long as the HMAC signature is correct.
     * Missing or revoked nonces are auto-restored so links survive Redis/DB resets
     * and accidental revocations.
     */
    private String resolvePermanentNonce(String nonce, UUID expectedUserId, String ip) {
        String expected = expectedUserId.toString();

        String cached = redisGet(NONCE_KEY_PREFIX + nonce);
        if (expected.equals(cached)) {
            return expected;
        }

        AdminMagicLinkNonceEntity entity = nonce_repository.findById(nonce).orElse(null);
        if (entity != null) {
            if (!entity.getUserId().equals(expectedUserId)) {
                LOG.warn("Magic link validation failed: permanent token userId mismatch (ip={})", ip);
                throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Token invalide.");
            }
            if (entity.isRevoked()) {
                entity.setRevoked(false);
                nonce_repository.save(entity);
                LOG.info("Permanent magic link nonce auto-restored after revocation (ip={})", ip);
            }
            warmRedisCache(nonce, expected, true);
            return expected;
        }

        LOG.info("Permanent magic link nonce missing — auto-registering from signed token (ip={})", ip);
        AdminMagicLinkNonceEntity created = new AdminMagicLinkNonceEntity();
        created.setNonce(nonce);
        created.setUserId(expectedUserId);
        created.setExpiresAt(PERMANENT_EXPIRY);
        created.setRevoked(false);
        created.setCreatedAt(Instant.now());
        nonce_repository.save(created);
        warmRedisCache(nonce, expected, true);
        return expected;
    }

    private static boolean isPermanentToken(long tokenExp) {
        return tokenExp >= PERMANENT_EXP_EPOCH;
    }

    /**
     * Writes a nonce → userId mapping to Redis.
     * If permanent, no TTL is set (key persists until explicitly deleted).
     * If sliding, TTL is reset to {@code ttlMinutes}.
     */
    private void warmRedisCache(String nonce, String user_id, boolean permanent) {
        StringRedisTemplate redis = redis();
        if (redis == null) {
            return;
        }
        try {
            if (permanent) {
                // No TTL: Redis key lives forever (or until explicit DEL)
                redis.opsForValue().set(NONCE_KEY_PREFIX + nonce, user_id);
            } else {
                redis.opsForValue().set(
                        NONCE_KEY_PREFIX + nonce,
                        user_id,
                        Duration.ofMinutes(props.getTtlMinutes())
                );
            }
        } catch (RuntimeException e) {
            // Cache write failures must never break authentication.
            LOG.warn("Redis cache write failed (nonce warm-up ignored): {}", e.getMessage());
        }
    }

    /**
     * Returns the Redis template when available, otherwise {@code null}.
     */
    private StringRedisTemplate redis() {
        return redis_provider.getIfAvailable();
    }

    /**
     * Best-effort cache read. Returns {@code null} on miss <em>or</em> failure,
     * which always falls back to the PostgreSQL lookup.
     */
    private String redisGet(String key) {
        StringRedisTemplate redis = redis();
        if (redis == null) {
            return null;
        }
        try {
            return redis.opsForValue().get(key);
        } catch (RuntimeException e) {
            LOG.warn("Redis cache read failed, falling back to PostgreSQL: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Best-effort cache invalidation.
     */
    private void redisDelete(String key) {
        StringRedisTemplate redis = redis();
        if (redis == null) {
            return;
        }
        try {
            redis.delete(key);
        } catch (RuntimeException e) {
            LOG.warn("Redis cache delete failed (ignored): {}", e.getMessage());
        }
    }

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
