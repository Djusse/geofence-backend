package com.yowyob.geofence.domain.port.in;

import java.time.Duration;
import java.util.UUID;

/**
 * Input port for the mobile pairing token flow (L8).
 *
 * <p>Two entry points share one contract:</p>
 * <ul>
 *   <li>{@link #issueToken} — authenticated, called by the web console to mint
 *       the short URL that goes into the pairing QR;</li>
 *   <li>{@link #resolvePayload} — public, called by the mobile app right after
 *       scanning that QR. It returns the complete configuration, including the
 *       device-imposed transmission interval.</li>
 * </ul>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public interface ManageMobileConfigTokenUseCase {

    /**
     * Mints a token for one device of one object on the given platform.
     *
     * @param validity requested lifetime; {@code null} falls back on the
     *                 configured default and the value is clamped into
     *                 {@code MobileConfigToken.MIN_VALIDITY..MAX_VALIDITY}
     * @param created_by user that triggered the mint, may be {@code null}
     * @throws com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException
     *         when the object is not on that platform
     * @throws com.yowyob.geofence.domain.exception.DeviceNotFoundException
     *         when the device is not carried by that object
     * @throws com.yowyob.geofence.domain.exception.MobileConfigUnavailableException
     *         when the device cannot be paired with a QR code
     */
    MobileConfigTokenIssued issueToken(
            UUID platform_id,
            UUID object_id,
            UUID device_id,
            Duration validity,
            UUID created_by
    );

    /**
     * Resolves the full configuration from the raw token carried by a QR code.
     *
     * @throws com.yowyob.geofence.domain.exception.MobileConfigTokenNotFoundException
     *         when no row matches the token digest
     * @throws com.yowyob.geofence.domain.exception.MobileConfigTokenExpiredException
     *         when the token exists but is expired or revoked
     * @throws com.yowyob.geofence.domain.exception.MobileConfigUnavailableException
     *         when the device or its object can no longer be paired
     */
    MobileConfigPayload resolvePayload(String raw_token);

    /** Revokes every live token of a device, e.g. after an API-key rotation. */
    void revokeAllForDevice(UUID device_id);
}
