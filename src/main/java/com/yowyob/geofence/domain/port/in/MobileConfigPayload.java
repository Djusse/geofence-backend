package com.yowyob.geofence.domain.port.in;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Full pairing configuration resolved from a token (L8).
 *
 * <p>{@code configuration} is the same {@code geofence-mobile-config} v1 map the
 * web app used to inline in the QR image, so the mobile app applies it through
 * the exact same code path — nothing is lost to QR density limits.</p>
 *
 * @param objectId       object the token points to
 * @param deviceId       device the token points to
 * @param deviceKind     wire value of the device kind ({@code mobile_app}, ...)
 * @param objectName     human readable object name, echoed for the mobile UI
 * @param configuration  the {@code geofence-mobile-config} v1 payload
 * @param expiresAt      instant after which the token stops resolving
 * @param resolvedAt     instant of this resolution
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public record MobileConfigPayload(
        UUID objectId,
        UUID deviceId,
        String deviceKind,
        String objectName,
        Map<String, Object> configuration,
        Instant expiresAt,
        Instant resolvedAt
) {
}
