package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PredefinedRouteEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface PredefinedRouteJpaRepository extends JpaRepository<PredefinedRouteEntity, UUID> {
    Optional<PredefinedRouteEntity> findByGeospatialParameterId(UUID geospatialParameterId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PredefinedRouteEntity r where r.geospatialParameterId = :pid")
    void deleteByGeospatialParameterId(@Param("pid") UUID geospatialParameterId);
}
