package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Request payload for updating a possible value (partial update).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record UpdatePossibleValueRequest(
        @JsonProperty("value") String value,
        @JsonProperty("triggers_alert") Boolean triggersAlert
) {}
