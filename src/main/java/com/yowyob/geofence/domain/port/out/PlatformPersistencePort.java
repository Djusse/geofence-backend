package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.Platform;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for platform persistence operations.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface PlatformPersistencePort {
    Platform save(Platform platform);
    Optional<Platform> findById(UUID id);
    Optional<Platform> findByDeveloperIdAndName(UUID developer_id, String name);
    List<Platform> findAllByDeveloperId(UUID developer_id);
    List<Platform> findAll();
    long countByDeveloperId(UUID developer_id);
    long countByDeveloperIdAndActive(UUID developer_id, boolean active);

    /** Platforms whose {@code created_at} falls in {@code [from, to)} UTC. */
    long countCreatedBetween(Instant from, Instant to);

    /** Most recently created platforms, newest first. */
    List<Platform> findRecent(int limit);
}
