package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import com.yowyob.geofence.domain.port.in.MobileConfigTokenIssued;

import java.time.Instant;
import java.util.UUID;

/**
 * Response of {@code POST /v1/objets/{objetId}/appareil/qr-token} (L8.3).
 *
 * <p>{@code jeton} is returned exactly once and is never retrievable again: only
 * its digest is stored. {@code urlConfiguration} already embeds it, so the web
 * console only has to encode that URL in the QR image.</p>
 *
 * @param id                identifier of the token row
 * @param objetId           object the pairing points to
 * @param appareilId        device the pairing points to
 * @param jeton             raw secret to encode in the QR, never persisted
 * @param urlConfiguration  URL to encode in the QR code
 * @param expireLe          moment after which the QR stops resolving
 * @param creeLe            mint instant
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public record JetonConfigMobileV1(
        UUID id,
        UUID objetId,
        UUID appareilId,
        String jeton,
        String urlConfiguration,
        Instant expireLe,
        Instant creeLe
) {

    public static JetonConfigMobileV1 fromDomain(MobileConfigTokenIssued issued) {
        return new JetonConfigMobileV1(
                issued.tokenId(),
                issued.objectId(),
                issued.deviceId(),
                issued.rawToken(),
                issued.configUrl(),
                issued.expiresAt(),
                issued.createdAt()
        );
    }
}
