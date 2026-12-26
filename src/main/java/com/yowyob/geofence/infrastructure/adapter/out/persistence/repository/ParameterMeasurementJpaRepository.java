package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ParameterMeasurementEntity;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

public interface ParameterMeasurementJpaRepository extends JpaRepository<ParameterMeasurementEntity, UUID> {

    List<ParameterMeasurementEntity> findByParameterIdOrderByRecordedAtDesc(UUID parameterId, Pageable pageable);

    @Query("select m from ParameterMeasurementEntity m where m.parameterId = :pid and m.recordedAt >= :since order by m.recordedAt asc")
    List<ParameterMeasurementEntity> findSince(@Param("pid") UUID parameterId, @Param("since") Instant since);

    @Query("select m from ParameterMeasurementEntity m where m.parameterId = :pid and m.recordedAt >= :from and m.recordedAt <= :to order by m.recordedAt asc")
    List<ParameterMeasurementEntity> findBetween(@Param("pid") UUID parameterId, @Param("from") Instant from, @Param("to") Instant to);

    /** One row per parameter: object id, date of its latest measurement (null when never measured). */
    @Query("""
            select p.objectId, (select max(m.recordedAt) from ParameterMeasurementEntity m where m.parameterId = p.id)
            from ParameterEntity p
            where p.objectId in (select o.id from PlatformObjectEntity o where o.platformId = :platformId)
            """)
    List<Object[]> findLatestDateByObject(@Param("platformId") UUID platformId);

    @Query("""
            select max(m.recordedAt) from ParameterMeasurementEntity m
            where m.parameterId in (select p.id from ParameterEntity p where p.objectId = :objectId)
            """)
    Instant findLatestDate(@Param("objectId") UUID objectId);

    @Transactional
    @Modifying
    void deleteAllByParameterId(UUID parameterId);

    @Query("""
            select coalesce(sum(m.occurrenceCount), 0)
            from ParameterMeasurementEntity m
            where m.recordedAt >= :from and m.recordedAt < :to
            """)
    long sumOccurrenceCountBetween(@Param("from") Instant from, @Param("to") Instant to);

    @Query("""
            select coalesce(sum(m.occurrenceCount), 0)
            from ParameterMeasurementEntity m
            where m.recordedAt >= :from and m.recordedAt < :to
            and m.parameterId in (
                select p.id from ParameterEntity p
                where p.objectId in (
                    select o.id from PlatformObjectEntity o
                    where o.platformId = :platformId
                )
            )
            """)
    long sumOccurrenceCountByPlatformIdBetween(@Param("platformId") UUID platformId, @Param("from") Instant from, @Param("to") Instant to);
}
