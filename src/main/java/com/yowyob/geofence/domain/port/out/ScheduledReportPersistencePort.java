package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.ScheduledReport;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for scheduled report persistence.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface ScheduledReportPersistencePort {

    ScheduledReport save(ScheduledReport report);

    List<ScheduledReport> findAllByUserId(UUID user_id);

    Optional<ScheduledReport> findByIdAndUserId(UUID report_id, UUID user_id);

    void deleteByIdAndUserId(UUID report_id, UUID user_id);

    List<ScheduledReport> findAllActiveDueBefore(java.time.Instant now);
}
