package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SubscriptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA Repository for Subscriptions.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface SubscriptionJpaRepository extends JpaRepository<SubscriptionEntity, UUID> {

    @Query("SELECT s FROM SubscriptionEntity s WHERE s.userId = :userId AND s.active = true")
    Optional<SubscriptionEntity> findActiveByUserId(@Param("userId") UUID userId);

    List<SubscriptionEntity> findAllByUserId(UUID userId);

    List<SubscriptionEntity> findAllByActiveTrue();

    List<SubscriptionEntity> findAllByOrderByCreatedAtAsc();
}
