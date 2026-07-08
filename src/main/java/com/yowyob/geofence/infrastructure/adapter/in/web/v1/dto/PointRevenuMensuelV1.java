package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;

/**
 * Monthly recurring revenue point for charts.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record PointRevenuMensuelV1(
        String periode,
        BigDecimal ca
) {
}
