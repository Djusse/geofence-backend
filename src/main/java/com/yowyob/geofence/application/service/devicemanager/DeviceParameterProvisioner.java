package com.yowyob.geofence.application.service.devicemanager;

import com.yowyob.geofence.domain.model.ParameterDetails;
import com.yowyob.geofence.domain.port.out.ParameterDetailsPersistencePort;
import com.yowyob.geofence.domain.exception.ParameterLimitExceededException;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.devicemanager.DeviceModel;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDevice;
import com.yowyob.geofence.domain.model.devicemanager.ModelMeasure;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Gives an object one parameter per measure of its sensor. Runs at activation, then before each
 * reading: a measure added to the model, or skipped because of the plan limit, is created as soon
 * as it becomes possible. A parameter deleted by the customer is never recreated.
 */
@Service
public class DeviceParameterProvisioner {

    private static final BigDecimal PRECISION = new BigDecimal("0.01");

    private final ManageParameterUseCase parameters;
    private final DeviceManagerPersistencePort persistence;
    private final ParameterDetailsPersistencePort details;

    public DeviceParameterProvisioner(
            ManageParameterUseCase parameters, DeviceManagerPersistencePort persistence, ParameterDetailsPersistencePort details
    ) {
        this.parameters = parameters;
        this.persistence = persistence;
        this.details = details;
    }

    /**
     * @param names   current parameter name fed by each measure key
     * @param created parameters created or adopted by this call
     * @param skipped measures left out because the plan does not allow more parameters
     */
    public record Provision(Map<String, String> names, List<String> created, List<String> skipped) {
    }

    public Provision provision(UUID platform_id, UUID object_id, ManagedDevice device, DeviceModel model) {
        Map<UUID, ObjectParameter> by_id = new HashMap<>();
        List<ObjectParameter> existing = parameters.listParameters(platform_id, object_id, null);
        existing.forEach(parameter -> by_id.put(parameter.id(), parameter));

        Map<String, UUID> ids = new HashMap<>(device.parameterIds());
        List<String> created = new ArrayList<>();
        List<String> skipped = new ArrayList<>();
        for (ModelMeasure measure : model.measures()) {
            if (ids.containsKey(measure.key())) {
                continue;
            }
            ObjectParameter parameter = existing.stream()
                    .filter(p -> p.parameter_type() == measure.type() && !ids.containsValue(p.id())
                            && (p.name().equalsIgnoreCase(measure.name())
                            || p.name().equalsIgnoreCase(measure.parameterName())))
                    .findFirst().orElse(null);
            if (parameter == null) {
                try {
                    parameter = create(platform_id, object_id, measure);
                } catch (ParameterLimitExceededException e) {
                    skipped.add(measure.parameterName());
                    continue;
                }
            }
            by_id.put(parameter.id(), parameter);
            ids.put(measure.key(), parameter.id());
            created.add(parameter.name());
        }
        if (!created.isEmpty()) {
            persistence.saveParameterIds(device.id(), object_id, ids);
        }

        Map<String, String> names = new HashMap<>();
        ids.forEach((key, id) -> {
            if (by_id.containsKey(id)) {
                names.put(key, by_id.get(id).name());
            }
        });
        return new Provision(names, created, skipped);
    }

    private ObjectParameter create(UUID platform_id, UUID object_id, ModelMeasure measure) {
        String name = measure.parameterName();
        ObjectParameter parameter = switch (measure.type()) {
            case NUMERIC -> parameters.createNumericParameter(platform_id, object_id, name, "{}", PRECISION);
            case STRING -> parameters.createStringParameter(platform_id, object_id, name, "{}");
            case GEOSPATIAL -> parameters.createGeospatialParameter(platform_id, object_id, name, "{}");
        };
        if (measure.unit() != null && !measure.unit().isBlank()) {
            details.save(parameter.id(), new ParameterDetails(measure.unit(), null));
        }
        return parameter;
    }
}
