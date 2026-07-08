package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.PossibleValue;

import java.time.Instant;
import java.util.UUID;

/**
 * Response payload for a STRING parameter possible value.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public record PossibleValueResponse(
        @JsonProperty("id") UUID id,
        @JsonProperty("parameter_id") UUID parameterId,
        @JsonProperty("value") String value,
        @JsonProperty("triggers_alert") boolean triggersAlert,
        @JsonProperty("created_at") Instant createdAt
) {
    public static PossibleValueResponse fromDomain(PossibleValue v) {
        return new PossibleValueResponse(
                v.id(), v.stringParameterId(), v.value(), v.triggersAlert(), v.createdAt()
        );
    }
}
