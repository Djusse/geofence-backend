package com.yowyob.geofence.infrastructure.persistence.repository;

import com.yowyob.geofence.infrastructure.persistence.entity.ObjectTypeTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface ObjectTypeTemplateRepository extends JpaRepository<ObjectTypeTemplateEntity, UUID> {
    Optional<ObjectTypeTemplateEntity> findByName(String name);
}
