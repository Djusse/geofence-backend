package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.EnsurePersonalPlatformUseCase;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Resolves platform context for V1 dashboard users.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1PlatformContextService implements EnsurePersonalPlatformUseCase {

    private static final String PERSONAL_PLATFORM_NAME = "Espace personnel";

    private final PlatformPersistencePort platform_persistence_port;
    private final UserPersistencePort user_persistence_port;

    public V1PlatformContextService(
            PlatformPersistencePort platform_persistence_port,
            UserPersistencePort user_persistence_port
    ) {
        this.platform_persistence_port = platform_persistence_port;
        this.user_persistence_port = user_persistence_port;
    }

    @Override
    public Platform ensurePersonalPlatform(UUID user_id) {
        UserAccount user = user_persistence_port.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + user_id));
        if (user.role() != UserRole.INDIVIDUAL) {
            throw new IllegalArgumentException("Personal platform is only for individual users.");
        }

        List<Platform> existing = platform_persistence_port.findAllByDeveloperId(user_id);
        if (!existing.isEmpty()) {
            return existing.get(0);
        }

        Platform platform = Platform.create(user_id, PERSONAL_PLATFORM_NAME, "Plateforme virtuelle particulier");
        return platform_persistence_port.save(platform);
    }

    public UUID resolvePlatformId(UUID user_id, UserRole role, UUID jwt_platform_id) {
        if (role == UserRole.INDIVIDUAL) {
            return ensurePersonalPlatform(user_id).id();
        }
        if (role == UserRole.DEVELOPER) {
            if (jwt_platform_id != null) {
                return jwt_platform_id;
            }
            List<Platform> platforms = platform_persistence_port.findAllByDeveloperId(user_id);
            if (platforms.isEmpty()) {
                throw new IllegalArgumentException("Aucune plateforme associée au compte.");
            }
            return platforms.get(0).id();
        }
        return jwt_platform_id;
    }
}
