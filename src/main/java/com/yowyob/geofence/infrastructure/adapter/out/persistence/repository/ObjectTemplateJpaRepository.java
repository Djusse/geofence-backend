package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.ObjectTemplateEntity;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

/**
 * Spring Data repository for object templates.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface ObjectTemplateJpaRepository extends JpaRepository<ObjectTemplateEntity, UUID> {
    List<ObjectTemplateEntity> findAllByPlatformId(UUID platformId);
}
