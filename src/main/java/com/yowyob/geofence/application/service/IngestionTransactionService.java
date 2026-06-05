package com.yowyob.geofence.application.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.application.service.support.MeasurementValueParser;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.IngestionResult;
import com.yowyob.geofence.domain.model.MeasurementStorageResult;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.port.in.GeospatialMeasurementStorageAgent;
import com.yowyob.geofence.domain.port.in.NumericMeasurementStorageAgent;
import com.yowyob.geofence.domain.port.in.StringMeasurementStorageAgent;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import org.locationtech.jts.geom.Point;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Ingestion agent (transactional part): validates the object, delegates storage to a
 * type-specific agent, always updates last_value and evaluates rules. Runs in a single
 * transaction so that measurements, last values and raised alerts commit atomically;
 * notification dispatch happens afterwards (see {@link MeasurementIngestionService}).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class IngestionTransactionService {

    /** Result of the transactional ingest plus the alerts/recipient to notify afterwards. */
    public record IngestOutcome(IngestionResult result, List<Alert> alerts, ResolvedRecipient recipient) {
    }

    private final PlatformObjectPersistencePort objects;
    private final ParameterPersistencePort parameters;
    private final ParameterCacheService parameterCache;
    private final RuleEvaluationService ruleEvaluation;
    private final RecipientResolver recipientResolver;
    private final MeasurementValueParser parser;
    private final NumericMeasurementStorageAgent numericStorageAgent;
    private final StringMeasurementStorageAgent stringStorageAgent;
    private final GeospatialMeasurementStorageAgent geospatialStorageAgent;
    private final ObjectMapper objectMapper = new ObjectMapper();

    public IngestionTransactionService(
            PlatformObjectPersistencePort objects,
            ParameterPersistencePort parameters,
            ParameterCacheService parameterCache,
            RuleEvaluationService ruleEvaluation,
            RecipientResolver recipientResolver,
            MeasurementValueParser parser,
            NumericMeasurementStorageAgent numericStorageAgent,
            StringMeasurementStorageAgent stringStorageAgent,
            GeospatialMeasurementStorageAgent geospatialStorageAgent
    ) {
        this.objects = objects;
        this.parameters = parameters;
        this.parameterCache = parameterCache;
        this.ruleEvaluation = ruleEvaluation;
        this.recipientResolver = recipientResolver;
        this.parser = parser;
        this.numericStorageAgent = numericStorageAgent;
        this.stringStorageAgent = stringStorageAgent;
        this.geospatialStorageAgent = geospatialStorageAgent;
    }

    @Transactional
    public IngestOutcome ingest(UUID objectId, Map<String, Object> values, Instant recordedAt) {
        PlatformObject object = objects.findById(objectId)
                .orElseThrow(() -> new PlatformObjectNotFoundException("Object not found: " + objectId));
        if (!object.isActive()) {
            throw new InactivePlatformObjectException("Object is inactive: " + objectId);
        }
        if (values == null || values.isEmpty()) {
            throw new IllegalArgumentException("Measurement payload cannot be empty");
        }

        ResolvedRecipient recipient = recipientResolver.resolve(object);
        Instant timestamp = recordedAt != null ? recordedAt : Instant.now();

        Map<String, ObjectParameter> byName = new HashMap<>();
        for (ObjectParameter param : parameterCache.getParametersForObject(objectId)) {
            byName.put(param.name(), param);
        }

        List<String> accepted = new ArrayList<>();
        List<String> stored = new ArrayList<>();
        List<String> aggregated = new ArrayList<>();
        List<IngestionResult.SkippedStorage> skippedStorage = new ArrayList<>();
        List<IngestionResult.Ignored> ignored = new ArrayList<>();
        List<Alert> raised = new ArrayList<>();

        for (Map.Entry<String, Object> entry : values.entrySet()) {
            String name = entry.getKey();
            ObjectParameter param = byName.get(name);
            if (param == null) {
                ignored.add(new IngestionResult.Ignored(name, "unknown parameter"));
                continue;
            }
            try {
                ParameterMeasurement candidate = buildMeasurement(param, name, entry.getValue(), timestamp);
                MeasurementStorageResult storage = delegateStorage(param, candidate);
                ParameterMeasurement effective = storage.effectiveMeasurement();

                param.updateLastValue(lastValue(param, effective));
                parameters.save(param);
                parameterCache.updateCachedParameter(objectId, param);
                raised.addAll(ruleEvaluation.evaluate(object, param, effective, recipient));

                accepted.add(name);
                switch (storage.outcome()) {
                    case STORED -> stored.add(name);
                    case AGGREGATED -> aggregated.add(name);
                    case SKIPPED_STORAGE -> skippedStorage.add(
                            new IngestionResult.SkippedStorage(name, storage.reason())
                    );
                }
            } catch (IllegalArgumentException | InvalidRuleConfigurationException e) {
                ignored.add(new IngestionResult.Ignored(name, e.getMessage()));
            }
        }

        IngestionResult result = new IngestionResult(
                objectId, accepted, stored, aggregated, skippedStorage, ignored, raised.size(), timestamp
        );
        return new IngestOutcome(result, raised, recipient);
    }

    private MeasurementStorageResult delegateStorage(ObjectParameter param, ParameterMeasurement candidate) {
        return switch (param.parameter_type()) {
            case NUMERIC -> numericStorageAgent.storeIfSignificant((NumericParameter) param, candidate);
            case STRING -> stringStorageAgent.storeOrAggregate(param, candidate);
            case GEOSPATIAL -> geospatialStorageAgent.storeIfSignificant(param, candidate);
        };
    }

    private ParameterMeasurement buildMeasurement(
            ObjectParameter param, String name, Object raw, Instant timestamp
    ) {
        String rawJson = rawJson(name, raw);
        return switch (param.parameter_type()) {
            case NUMERIC -> ParameterMeasurement.numeric(param.id(), parser.parseNumeric(raw), rawJson, timestamp);
            case STRING -> ParameterMeasurement.string(param.id(), parser.parseString(raw), rawJson, timestamp);
            case GEOSPATIAL -> ParameterMeasurement.geospatial(param.id(), parser.parsePoint(raw), rawJson, timestamp);
        };
    }

    private String lastValue(ObjectParameter param, ParameterMeasurement measurement) {
        return switch (param.parameter_type()) {
            case NUMERIC -> measurement.numericValue().stripTrailingZeros().toPlainString();
            case STRING -> measurement.stringValue();
            case GEOSPATIAL -> {
                Point p = measurement.geoPoint();
                yield String.format("%.6f,%.6f", p.getY(), p.getX());
            }
        };
    }

    private String rawJson(String name, Object raw) {
        try {
            return objectMapper.writeValueAsString(Map.of(name, raw == null ? BigDecimal.ZERO : raw));
        } catch (Exception e) {
            return null;
        }
    }
}
