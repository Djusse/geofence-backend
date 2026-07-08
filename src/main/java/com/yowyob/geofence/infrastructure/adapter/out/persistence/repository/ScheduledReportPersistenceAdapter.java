package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.ScheduledReport;
import com.yowyob.geofence.domain.port.out.ScheduledReportPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.ScheduledReportPersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for scheduled reports.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class ScheduledReportPersistenceAdapter implements ScheduledReportPersistencePort {

    private final ScheduledReportJpaRepository scheduled_report_jpa_repository;
    private final ScheduledReportPersistenceMapper scheduled_report_persistence_mapper;

    public ScheduledReportPersistenceAdapter(
            ScheduledReportJpaRepository scheduled_report_jpa_repository,
            ScheduledReportPersistenceMapper scheduled_report_persistence_mapper
    ) {
        this.scheduled_report_jpa_repository = scheduled_report_jpa_repository;
        this.scheduled_report_persistence_mapper = scheduled_report_persistence_mapper;
    }

    @Override
    public ScheduledReport save(ScheduledReport report) {
        return scheduled_report_persistence_mapper.toDomain(
                scheduled_report_jpa_repository.save(scheduled_report_persistence_mapper.toEntity(report))
        );
    }

    @Override
    public List<ScheduledReport> findAllByUserId(UUID user_id) {
        return scheduled_report_jpa_repository.findAllByUserIdOrderByCreatedAtDesc(user_id).stream()
                .map(scheduled_report_persistence_mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<ScheduledReport> findByIdAndUserId(UUID report_id, UUID user_id) {
        return scheduled_report_jpa_repository.findByIdAndUserId(report_id, user_id)
                .map(scheduled_report_persistence_mapper::toDomain);
    }

    @Override
    public void deleteByIdAndUserId(UUID report_id, UUID user_id) {
        scheduled_report_jpa_repository.deleteByIdAndUserId(report_id, user_id);
    }

    @Override
    public List<ScheduledReport> findAllActiveDueBefore(java.time.Instant now) {
        return scheduled_report_jpa_repository.findAllByEstActifTrueAndProchainEnvoiAtLessThanEqual(now).stream()
                .map(scheduled_report_persistence_mapper::toDomain)
                .toList();
    }
}
