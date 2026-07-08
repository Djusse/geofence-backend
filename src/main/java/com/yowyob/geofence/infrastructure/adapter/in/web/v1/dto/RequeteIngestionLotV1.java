package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * Batch device measurement ingestion body for {@code POST /v1/mesures/{objetId}/lot}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public record RequeteIngestionLotV1(
        List<RequeteIngestionMesureV1> mesures
) {
}
