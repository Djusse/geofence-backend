package com.yowyob.geofence.infrastructure.persistence.repository;

import com.yowyob.geofence.infrastructure.persistence.entity.AlertEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface AlertRepository extends JpaRepository<AlertEntity, UUID> {
    List<AlertEntity> findByObjectInstanceIdOrderByTriggeredAtDesc(UUID objectId);
}
