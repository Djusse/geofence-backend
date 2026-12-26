package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SimpleThresholdRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface SimpleThresholdRuleJpaRepository extends JpaRepository<SimpleThresholdRuleEntity, UUID> {
    Optional<SimpleThresholdRuleEntity> findByNumericParameterId(UUID numericParameterId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from SimpleThresholdRuleEntity r where r.numericParameterId = :pid")
    void deleteByNumericParameterId(@Param("pid") UUID numericParameterId);
}
