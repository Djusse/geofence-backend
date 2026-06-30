package com.yowyob.geofence.infrastructure.persistence.repository;

import com.yowyob.geofence.infrastructure.persistence.entity.ParameterTypeTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface ParameterTypeTemplateRepository extends JpaRepository<ParameterTypeTemplateEntity, UUID> {
    List<ParameterTypeTemplateEntity> findByTemplateId(UUID templateId);
}
