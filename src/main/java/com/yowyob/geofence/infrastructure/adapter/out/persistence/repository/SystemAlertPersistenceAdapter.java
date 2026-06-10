package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.SystemAlert;
import com.yowyob.geofence.domain.port.out.SystemAlertPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.SystemAlertPersistenceMapper;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;

/**
 * Persistence adapter for SuperAdmin system alerts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class SystemAlertPersistenceAdapter implements SystemAlertPersistencePort {

    private final SystemAlertJpaRepository system_alert_jpa_repository;
    private final SystemAlertPersistenceMapper system_alert_persistence_mapper;

    public SystemAlertPersistenceAdapter(
            SystemAlertJpaRepository system_alert_jpa_repository,
            SystemAlertPersistenceMapper system_alert_persistence_mapper
    ) {
        this.system_alert_jpa_repository = system_alert_jpa_repository;
        this.system_alert_persistence_mapper = system_alert_persistence_mapper;
    }

    @Override
    public SystemAlert save(SystemAlert alert) {
        return system_alert_persistence_mapper.toDomain(
                system_alert_jpa_repository.save(system_alert_persistence_mapper.toEntity(alert))
        );
    }

    @Override
    public Optional<SystemAlert> findOpenByType(String alert_type) {
        return system_alert_jpa_repository.findByAlertTypeAndStatut(alert_type, SystemAlert.STATUT_OUVERT)
                .map(system_alert_persistence_mapper::toDomain);
    }

    @Override
    public List<SystemAlert> findRecent(int limit) {
        int size = Math.max(1, Math.min(limit, 200));
        return system_alert_jpa_repository.findAllByOrderByUpdatedAtDesc(PageRequest.of(0, size)).stream()
                .map(system_alert_persistence_mapper::toDomain)
                .toList();
    }
}
