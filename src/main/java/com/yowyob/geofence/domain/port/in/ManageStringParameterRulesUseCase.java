package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.PossibleValue;

import java.util.List;
import java.util.UUID;

/**
 * Input port for managing STRING parameter rules (possible values).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public interface ManageStringParameterRulesUseCase {

    List<PossibleValue> listPossibleValues(UUID platformId, UUID objectId, UUID parameterId);

    PossibleValue addPossibleValue(UUID platformId, UUID objectId, UUID parameterId, String value, boolean triggersAlert);

    List<PossibleValue> replacePossibleValues(UUID platformId, UUID objectId, UUID parameterId, List<PossibleValueInput> values);

    PossibleValue updatePossibleValue(UUID platformId, UUID objectId, UUID parameterId, UUID valueId, String value, Boolean triggersAlert);

    void deletePossibleValue(UUID platformId, UUID objectId, UUID parameterId, UUID valueId);

    /** Lightweight carrier for bulk replacement. */
    record PossibleValueInput(String value, boolean triggersAlert) {}
}
