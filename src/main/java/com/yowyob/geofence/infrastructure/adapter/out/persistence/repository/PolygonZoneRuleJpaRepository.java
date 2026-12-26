package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PolygonZoneRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface PolygonZoneRuleJpaRepository extends JpaRepository<PolygonZoneRuleEntity, UUID> {
    List<PolygonZoneRuleEntity> findAllByGeospatialParameterId(UUID geospatialParameterId);

    Optional<PolygonZoneRuleEntity> findFirstByGeospatialParameterId(UUID geospatialParameterId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from PolygonZoneRuleEntity r where r.geospatialParameterId = :pid")
    void deleteByGeospatialParameterId(@Param("pid") UUID geospatialParameterId);
}
