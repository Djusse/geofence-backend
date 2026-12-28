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

    @Query("select m from ParameterMeasurementEntity m where m.parameterId = :pid and m.recordedAt >= :from and m.recordedAt <= :to order by m.recordedAt asc")
    List<ParameterMeasurementEntity> findBetween(@Param("pid") UUID parameterId, @Param("from") Instant from, @Param("to") Instant to);

    List<ParameterMeasurementEntity> findByParameterIdAndRecordedAtBetweenOrderByRecordedAtAsc(
            UUID parameterId, Instant from, Instant to, Pageable pageable);

    List<ParameterMeasurementEntity> findByParameterIdAndRecordedAtBetweenOrderByRecordedAtDesc(
            UUID parameterId, Instant from, Instant to, Pageable pageable);

    long countByParameterIdAndRecordedAtBetween(UUID parameterId, Instant from, Instant to);

    /** Cuts the range into {@code slices} of equal size and keeps the two extremes of each one. */
    @Query(nativeQuery = true, value = """
            select m.* from parameter_measurements m
            join (
                select s.id,
                       row_number() over (partition by s.slice order by s.numeric_value, s.recorded_at) as lowest,
                       row_number() over (partition by s.slice order by s.numeric_value desc, s.recorded_at desc) as highest
                from (
                    select id, numeric_value, recorded_at, ntile(:slices) over (order by recorded_at) as slice
                    from parameter_measurements
                    where parameter_id = :pid and recorded_at between :from and :to
                ) s
            ) r on r.id = m.id
            where r.lowest = 1 or r.highest = 1
            order by m.recorded_at
            """)
    List<ParameterMeasurementEntity> findExtremesBySlice(
            @Param("pid") UUID parameterId, @Param("from") Instant from, @Param("to") Instant to, @Param("slices") int slices);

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
