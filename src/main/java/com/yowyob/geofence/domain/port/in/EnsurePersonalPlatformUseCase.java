package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.Platform;

import java.util.UUID;

/**
 * Ensures an individual user owns a virtual platform workspace.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface EnsurePersonalPlatformUseCase {

    Platform ensurePersonalPlatform(UUID user_id);
}
