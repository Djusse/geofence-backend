package com.yowyob.geofence.infrastructure.persistence.repository;

import com.yowyob.geofence.infrastructure.persistence.entity.ParameterEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ParameterRepository extends JpaRepository<ParameterEntity, UUID> {
    List<ParameterEntity> findByObjectInstanceId(UUID objectInstanceId);
}
