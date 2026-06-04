package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.DuplicatePossibleValueException;
import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import com.yowyob.geofence.domain.exception.RuleNotFoundException;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.port.in.ManageStringParameterRulesUseCase;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

/**
 * Application service managing STRING parameter possible values.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Service
@Transactional
public class StringParameterRuleService implements ManageStringParameterRulesUseCase {

    private final ParameterRuleSupport support;
    private final PossibleValuePersistencePort possible_value_persistence_port;

    public StringParameterRuleService(
            ParameterRuleSupport support,
            PossibleValuePersistencePort possible_value_persistence_port
    ) {
        this.support = support;
        this.possible_value_persistence_port = possible_value_persistence_port;
    }

    @Override
    @Transactional(readOnly = true)
    public List<PossibleValue> listPossibleValues(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireParameterOfType(platformId, objectId, parameterId, ParameterType.STRING);
        return possible_value_persistence_port.findAllByStringParameterId(parameterId);
    }

    @Override
    public PossibleValue addPossibleValue(
            UUID platformId, UUID objectId, UUID parameterId, String value, boolean triggersAlert
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.STRING);
        PossibleValue candidate = PossibleValue.create(parameterId, value, triggersAlert);
        possible_value_persistence_port
                .findByParameterAndNormalized(parameterId, candidate.normalized())
                .ifPresent(existing -> {
                    throw new DuplicatePossibleValueException(
                            "Possible value already exists (case-insensitive): " + value
                    );
                });
        return possible_value_persistence_port.save(candidate);
    }

    @Override
    public List<PossibleValue> replacePossibleValues(
            UUID platformId, UUID objectId, UUID parameterId, List<PossibleValueInput> values
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.STRING);
        if (values == null || values.isEmpty()) {
            throw new InvalidRuleConfigurationException("At least one possible value is required");
        }
        Set<String> seen = new HashSet<>();
        List<PossibleValue> prepared = new ArrayList<>();
        for (PossibleValueInput input : values) {
            PossibleValue candidate = PossibleValue.create(parameterId, input.value(), input.triggersAlert());
            if (!seen.add(candidate.normalized())) {
                throw new DuplicatePossibleValueException(
                        "Duplicate possible value in payload (case-insensitive): " + input.value()
                );
            }
            prepared.add(candidate);
        }
        possible_value_persistence_port.deleteAllByStringParameterId(parameterId);
        List<PossibleValue> saved = new ArrayList<>();
        for (PossibleValue candidate : prepared) {
            saved.add(possible_value_persistence_port.save(candidate));
        }
        return saved;
    }

    @Override
    public PossibleValue updatePossibleValue(
            UUID platformId, UUID objectId, UUID parameterId, UUID valueId, String value, Boolean triggersAlert
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.STRING);
        PossibleValue existing = requireValue(parameterId, valueId);

        boolean newTriggers = triggersAlert != null ? triggersAlert : existing.triggersAlert();
        String newValue = value != null ? value : existing.value();

        PossibleValue updated = new PossibleValue(
                existing.id(), parameterId, newValue, newTriggers, existing.createdAt()
        );

        if (value != null && !updated.normalized().equals(existing.normalized())) {
            possible_value_persistence_port
                    .findByParameterAndNormalized(parameterId, updated.normalized())
                    .ifPresent(other -> {
                        throw new DuplicatePossibleValueException(
                                "Possible value already exists (case-insensitive): " + value
                        );
                    });
        }
        return possible_value_persistence_port.save(updated);
    }

    @Override
    public void deletePossibleValue(UUID platformId, UUID objectId, UUID parameterId, UUID valueId) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.STRING);
        PossibleValue existing = requireValue(parameterId, valueId);
        possible_value_persistence_port.deleteById(existing.id());
    }

    private PossibleValue requireValue(UUID parameterId, UUID valueId) {
        PossibleValue value = possible_value_persistence_port.findById(valueId)
                .orElseThrow(() -> new RuleNotFoundException("Possible value not found: " + valueId));
        if (!value.stringParameterId().equals(parameterId)) {
            throw new RuleNotFoundException(
                    "Possible value " + valueId + " does not belong to parameter " + parameterId
            );
        }
        return value;
    }
}
