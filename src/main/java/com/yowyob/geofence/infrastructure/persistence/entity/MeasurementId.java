package com.yowyob.geofence.infrastructure.persistence.entity;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.UUID;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class MeasurementId implements Serializable {
    private OffsetDateTime time;
    private UUID objectId;
    private UUID parameterId;
}
