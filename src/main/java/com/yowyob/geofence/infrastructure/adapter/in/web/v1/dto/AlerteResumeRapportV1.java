package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * Alert severity breakdown in a generated report.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record AlerteResumeRapportV1(
        String severite,
        long count
) {
}
