package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ParameterMeasurementEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ParameterMeasurementJpaRepository extends JpaRepository<ParameterMeasurementEntity, UUID> {

    List<ParameterMeasurementEntity> findByParameterIdOrderByRecordedAtDesc(UUID parameterId, Pageable pageable);

    @Query("select m from ParameterMeasurementEntity m where m.parameterId = :pid and m.recordedAt >= :since order by m.recordedAt asc")
    List<ParameterMeasurementEntity> findSince(@Param("pid") UUID parameterId, @Param("since") Instant since);

    @Query("select m from ParameterMeasurementEntity m where m.parameterId = :pid and m.recordedAt >= :from and m.recordedAt <= :to order by m.recordedAt asc")
    List<ParameterMeasurementEntity> findBetween(@Param("pid") UUID parameterId, @Param("from") Instant from, @Param("to") Instant to);
}
