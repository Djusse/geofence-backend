package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertStateEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertStateId;
import org.springframework.data.jpa.repository.JpaRepository;

public interface AlertStateJpaRepository extends JpaRepository<AlertStateEntity, AlertStateId> {
}
