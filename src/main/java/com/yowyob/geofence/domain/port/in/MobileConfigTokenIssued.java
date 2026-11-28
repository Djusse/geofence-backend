package com.yowyob.geofence.domain.port.in;

import java.time.Instant;
import java.util.UUID;

/**
 * Result of minting a mobile pairing token (L8).
 *
 * <p>{@code rawToken} is returned exactly once — it is embedded in the QR image
 * and never persisted, only its SHA-256 digest is. {@code configUrl} already
 * embeds that raw token, so the frontend only has to render it.</p>
 *
 * @param tokenId    identifier of the persisted token row
 * @param objectId   object the pairing points to
 * @param deviceId   device the pairing points to
 * @param rawToken   the secret to embed in the QR, never stored server-side
 * @param configUrl  absolute (or configured-prefix) URL to encode in the QR
 * @param expiresAt  instant after which the QR stops resolving
 * @param createdAt  mint instant
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public record MobileConfigTokenIssued(
        UUID tokenId,
        UUID objectId,
        UUID deviceId,
        String rawToken,
        String configUrl,
        Instant expiresAt,
        Instant createdAt
) {
}
