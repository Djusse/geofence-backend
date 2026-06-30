package com.yowyob.geofence.infrastructure.persistence.repository;

import com.yowyob.geofence.infrastructure.persistence.entity.MeasurementEntity;
import com.yowyob.geofence.infrastructure.persistence.entity.MeasurementId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.UUID;

@Repository
public interface MeasurementRepository extends JpaRepository<MeasurementEntity, MeasurementId> {
    
    List<MeasurementEntity> findByObjectIdAndTimeBetweenOrderByTimeDesc(
            UUID objectId, OffsetDateTime start, OffsetDateTime end);
            
    List<MeasurementEntity> findByParameterIdAndTimeBetweenOrderByTimeDesc(
            UUID parameterId, OffsetDateTime start, OffsetDateTime end);
}
