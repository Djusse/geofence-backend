package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.MobileConfigToken;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persists short-lived mobile pairing configuration tokens (L8).
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
public interface MobileConfigTokenPersistencePort {

    MobileConfigToken save(MobileConfigToken token);

    /** Resolves a token from the SHA-256 hex digest embedded in the QR URL. */
    Optional<MobileConfigToken> findByHash(String token_hash);

    Optional<MobileConfigToken> findById(UUID id);

    List<MobileConfigToken> findAllByDeviceId(UUID device_id);

    /** Latest still-valid token of a device, used to avoid minting duplicates. */
    Optional<MobileConfigToken> findLatestUsableByDeviceId(UUID device_id);

    /** Revokes every live token of a device (rotating the API key invalidates them). */
    void revokeAllByDeviceId(UUID device_id);
}
