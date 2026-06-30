package com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto;

import java.util.List;

/**
 * V1 DTO for string parameter configuration.
 * Contains allowed values and which ones trigger an alert.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-09
 */
public record ConfigurationChaineV1(
        List<String> valeursAutorisees,
        List<String> valeursDeclenchantes,
        String severite   // "avertissement" | "critique"
) {
}
