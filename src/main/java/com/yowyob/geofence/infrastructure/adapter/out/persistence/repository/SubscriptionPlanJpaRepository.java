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

    /** Deux plans de types différents peuvent porter le même nom (« Gratuit ») : on prend le premier. */
    Optional<SubscriptionPlanEntity> findFirstByNomIgnoreCaseAndEstActifTrueOrderByCreatedAtAsc(String nom);

    /** Tous statuts confondus : un plan désactivé continue de s'appliquer à ses abonnés. */
    Optional<SubscriptionPlanEntity> findFirstByNomIgnoreCaseAndTypePlanIgnoreCaseOrderByCreatedAtAsc(
            String nom, String typePlan);

    long countByTypePlanIgnoreCase(String typePlan);

    Optional<SubscriptionPlanEntity> findFirstByNomIgnoreCaseAndTypePlanIgnoreCaseAndEstActifTrueOrderByCreatedAtAsc(
            String nom, String typePlan);

    List<SubscriptionPlanEntity> findByEstActifTrue();
}
