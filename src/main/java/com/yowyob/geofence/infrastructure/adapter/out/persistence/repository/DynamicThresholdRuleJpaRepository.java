package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.DynamicThresholdRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface DynamicThresholdRuleJpaRepository extends JpaRepository<DynamicThresholdRuleEntity, UUID> {
    Optional<DynamicThresholdRuleEntity> findByNumericParameterId(UUID numericParameterId);

    // Time slots are removed by the database (ON DELETE CASCADE on time_slots.dynamic_rule_id).
    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from DynamicThresholdRuleEntity r where r.numericParameterId = :pid")
    void deleteByNumericParameterId(@Param("pid") UUID numericParameterId);
}
