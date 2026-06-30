package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ScheduledReportEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data repository for {@link ScheduledReportEntity}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface ScheduledReportJpaRepository extends JpaRepository<ScheduledReportEntity, UUID> {

    List<ScheduledReportEntity> findAllByUserIdOrderByCreatedAtDesc(UUID userId);

    Optional<ScheduledReportEntity> findByIdAndUserId(UUID id, UUID userId);

    void deleteByIdAndUserId(UUID id, UUID userId);

    List<ScheduledReportEntity> findAllByEstActifTrueAndProchainEnvoiAtLessThanEqual(java.time.Instant now);
}
