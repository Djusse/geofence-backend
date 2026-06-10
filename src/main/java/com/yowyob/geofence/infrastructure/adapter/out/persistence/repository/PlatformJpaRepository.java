package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PlatformEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA Repository for PlatformEntity.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Repository
public interface PlatformJpaRepository extends JpaRepository<PlatformEntity, UUID> {
    Optional<PlatformEntity> findByDeveloperIdAndName(UUID developerId, String name);
    List<PlatformEntity> findAllByDeveloperId(UUID developerId);
    long countByDeveloperId(UUID developerId);
    long countByDeveloperIdAndActive(UUID developerId, boolean active);

    long countByCreatedAtGreaterThanEqualAndCreatedAtLessThan(Instant from, Instant to);

    List<PlatformEntity> findByOrderByCreatedAtDesc(Pageable pageable);
}
