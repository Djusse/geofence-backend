package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ParameterEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data JPA repository for object parameters.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface ParameterJpaRepository extends JpaRepository<ParameterEntity, UUID> {
    List<ParameterEntity> findAllByObjectId(UUID objectId);
    List<ParameterEntity> findAllByObjectIdAndParameterType(UUID objectId, ParameterType parameterType);
    long countByObjectId(UUID objectId);
    long countByObjectIdAndParameterType(UUID objectId, ParameterType parameterType);
}
