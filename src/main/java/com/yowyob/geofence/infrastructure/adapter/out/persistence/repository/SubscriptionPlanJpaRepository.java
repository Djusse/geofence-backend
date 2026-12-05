package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SubscriptionPlanEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

/**
 * Spring Data repository for {@link SubscriptionPlanEntity}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public interface SubscriptionPlanJpaRepository extends JpaRepository<SubscriptionPlanEntity, String> {

    List<SubscriptionPlanEntity> findByTypePlanIgnoreCase(String typePlan);

    Optional<SubscriptionPlanEntity> findByNomIgnoreCase(String nom);

    Optional<SubscriptionPlanEntity> findByNomIgnoreCaseAndEstActifTrue(String nom);

    List<SubscriptionPlanEntity> findByEstActifTrue();
}
