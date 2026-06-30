package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import com.yowyob.geofence.domain.model.ParameterType;
import jakarta.persistence.Column;
import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * JPA entity for numeric parameters.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Entity
@Table(name = "numeric_parameters")
@DiscriminatorValue("NUMERIC")
@PrimaryKeyJoinColumn(name = "id")
public class NumericParameterEntity extends ParameterEntity {

    @Column(name = "storage_precision", nullable = false, precision = 38, scale = 6)
    private BigDecimal storagePrecision;

    protected NumericParameterEntity() {
        super();
    }

    public NumericParameterEntity(
            UUID id,
            UUID objectId,
            String name,
            String lastValue,
            BigDecimal storagePrecision,
            Instant createdAt,
            Instant updatedAt
    ) {
        super(id, objectId, name, lastValue, ParameterType.NUMERIC, createdAt, updatedAt);
        this.storagePrecision = storagePrecision;
    }

    public BigDecimal getStoragePrecision() {
        return storagePrecision;
    }

    public void setStoragePrecision(BigDecimal storagePrecision) {
        this.storagePrecision = storagePrecision;
    }
}
