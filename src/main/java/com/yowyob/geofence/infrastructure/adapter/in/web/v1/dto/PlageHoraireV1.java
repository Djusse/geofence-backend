package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.math.BigDecimal;

/**
 * V1 DTO for one time slot within a dynamic threshold rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record PlageHoraireV1(
        String heureDebut,   // "HH:mm"
        String heureFin,     // "HH:mm"
        BigDecimal valeurMin,
        BigDecimal valeurMax
) {
}
