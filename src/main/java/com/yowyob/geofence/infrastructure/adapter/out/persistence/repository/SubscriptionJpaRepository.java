package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SubscriptionEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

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

    /** The latest one wins: a duplicate must not break every screen that lists accounts. */
    Optional<SubscriptionEntity> findFirstByUserIdAndActiveTrueOrderByCreatedAtDesc(UUID userId);

    List<SubscriptionEntity> findAllByUserId(UUID userId);

    List<SubscriptionEntity> findAllByActiveTrue();

    List<SubscriptionEntity> findAllByOrderByCreatedAtAsc();

    /** Suit le renommage d'un plan plateforme : les abonnements y sont reliés par leur nom. */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE DeveloperSubscriptionEntity s SET s.name = :newName WHERE LOWER(s.name) = LOWER(:oldName)")
    int renameDeveloperSubscriptions(@Param("oldName") String oldName, @Param("newName") String newName);

    /** Idem pour les plans particulier. */
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("UPDATE IndividualSubscriptionEntity s SET s.name = :newName WHERE LOWER(s.name) = LOWER(:oldName)")
    int renameIndividualSubscriptions(@Param("oldName") String oldName, @Param("newName") String newName);
}
