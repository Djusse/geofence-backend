package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.TrendRuleEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

public interface TrendRuleJpaRepository extends JpaRepository<TrendRuleEntity, UUID> {
    Optional<TrendRuleEntity> findByNumericParameterId(UUID numericParameterId);

    @Transactional
    @Modifying(flushAutomatically = true, clearAutomatically = true)
    @Query("delete from TrendRuleEntity r where r.numericParameterId = :pid")
    void deleteByNumericParameterId(@Param("pid") UUID numericParameterId);
}
