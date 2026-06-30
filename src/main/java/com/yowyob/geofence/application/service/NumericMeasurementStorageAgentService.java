package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.port.in.NumericMeasurementStorageAgent;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;

/**
 * Persists a numeric reading only when it differs from the last stored value by at least
 * the parameter's {@link NumericParameter#storagePrecision()}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class NumericMeasurementStorageAgentService implements NumericMeasurementStorageAgent {

    private final ParameterMeasurementPersistencePort measurements;
    private final ParameterCacheService parameterCache;

    public NumericMeasurementStorageAgentService(
            ParameterMeasurementPersistencePort measurements,
            ParameterCacheService parameterCache
    ) {
        this.measurements = measurements;
        this.parameterCache = parameterCache;
    }

    @Override
    public MeasurementStorageResult storeIfSignificant(NumericParameter parameter, ParameterMeasurement candidate) {
        return parameterCache.getLastStoredMeasurement(parameter.id())
                .filter(latest -> latest.numericValue() != null && candidate.numericValue() != null)
                .map(latest -> {
                    BigDecimal delta = candidate.numericValue().subtract(latest.numericValue()).abs();
                    if (delta.compareTo(parameter.storagePrecision()) < 0) {
                        return MeasurementStorageResult.skipped(
                                candidate,
                                "delta below storage precision " + parameter.storagePrecision().stripTrailingZeros().toPlainString()
                        );
                    }
                    return stored(measurements.save(candidate));
                })
                .orElseGet(() -> stored(measurements.save(candidate)));
    }

    private MeasurementStorageResult stored(ParameterMeasurement saved) {
        parameterCache.recordLastStoredMeasurement(saved);
        return MeasurementStorageResult.stored(saved);
    }
}
