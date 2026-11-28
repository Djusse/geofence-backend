package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.yowyob.geofence.domain.port.in.MobileConfigPayload;

import java.time.Instant;
import java.util.Map;
import java.util.UUID;

/**
 * Response of the public {@code GET /v1/config-mobile/{token}} endpoint (L8.2).
 *
 * <p>{@code configuration} is the complete {@code geofence-mobile-config} v1
 * payload: parameter mappings, and — crucially — the device-imposed
 * {@code transmissionIntervalSeconds}. The mobile app applies it through the
 * same code path that it used for inline QR payloads.</p>
 *
 * @param objetId       object the pairing points to
 * @param appareilId    device the pairing points to
 * @param typeAppareil  wire value of the device kind
 * @param nomObjet      human readable object name
 * @param configuration the {@code geofence-mobile-config} v1 payload
 * @param expireLe      moment after which the link stops resolving
 * @param resoluLe      resolution instant
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public record ConfigMobileV1(
        UUID objetId,
        UUID appareilId,
        String typeAppareil,
        String nomObjet,
        Map<String, Object> configuration,
        Instant expireLe,
        Instant resoluLe
) {

    public static ConfigMobileV1 fromDomain(MobileConfigPayload payload) {
        return new ConfigMobileV1(
                payload.objectId(),
                payload.deviceId(),
                payload.deviceKind(),
                payload.objectName(),
                payload.configuration(),
                payload.expiresAt(),
                payload.resolvedAt()
        );
    }
}
