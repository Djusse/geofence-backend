package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SystemAlertEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for SuperAdmin system alerts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface SystemAlertJpaRepository extends JpaRepository<SystemAlertEntity, UUID> {

    Optional<SystemAlertEntity> findByAlertTypeAndStatut(String alert_type, String statut);

    List<SystemAlertEntity> findAllByOrderByUpdatedAtDesc(Pageable pageable);
}
