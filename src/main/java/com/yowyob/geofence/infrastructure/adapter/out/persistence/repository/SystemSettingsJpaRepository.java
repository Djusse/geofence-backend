package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SystemSettingsEntity;
import org.springframework.data.jpa.repository.JpaRepository;

/**
 * Spring Data JPA repository for the singleton system settings row.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface SystemSettingsJpaRepository extends JpaRepository<SystemSettingsEntity, Short> {
}
