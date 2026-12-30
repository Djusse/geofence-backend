package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertStateEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertStateId;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

public interface AlertStateJpaRepository extends JpaRepository<AlertStateEntity, AlertStateId> {

    List<AlertStateEntity> findAllByParameterId(UUID parameterId);

    @Transactional
    @Modifying
    void deleteAllByParameterId(UUID parameterId);
}
