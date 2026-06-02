package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.PlatformSummary;

import java.util.UUID;

/**
 * Use case port for retrieving platform dashboard summaries.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface GetPlatformSummaryUseCase {
    PlatformSummary getPlatformSummary(UUID developer_id);
}
