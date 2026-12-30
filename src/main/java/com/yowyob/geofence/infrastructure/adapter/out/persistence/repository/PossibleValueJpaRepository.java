package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PossibleValueEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Spring Data JPA repository for STRING parameter possible values.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public interface PossibleValueJpaRepository extends JpaRepository<PossibleValueEntity, UUID> {
    List<PossibleValueEntity> findAllByStringParameterIdOrderByCreatedAt(UUID stringParameterId);
    Optional<PossibleValueEntity> findByStringParameterIdAndValueNormalized(UUID stringParameterId, String valueNormalized);
    long countByStringParameterId(UUID stringParameterId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PossibleValueEntity v where v.stringParameterId = :pid")
    void deleteAllByStringParameterId(@Param("pid") UUID stringParameterId);
}
