package com.yowyob.geofence.application.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.exception.PlatformNotFoundException;
import com.yowyob.geofence.domain.model.ObjectTemplate;
import com.yowyob.geofence.domain.port.in.ManageObjectTemplateUseCase;
import com.yowyob.geofence.domain.port.out.ObjectTemplatePersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.UUID;

/**
 * Application service for platform object templates.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class ObjectTemplateService implements ManageObjectTemplateUseCase {

    private final ObjectTemplatePersistencePort object_template_persistence_port;
    private final PlatformPersistencePort platform_persistence_port;
    private final ObjectMapper object_mapper = new ObjectMapper();

    public ObjectTemplateService(
            ObjectTemplatePersistencePort object_template_persistence_port,
            PlatformPersistencePort platform_persistence_port
    ) {
        this.object_template_persistence_port = object_template_persistence_port;
        this.platform_persistence_port = platform_persistence_port;
    }

    @Override
    public ObjectTemplate create(UUID platform_id, String name, String description, String parameter_types_json) {
        requirePlatform(platform_id);
        ObjectTemplate template = ObjectTemplate.create(platform_id, name, description, parameter_types_json);
        return object_template_persistence_port.save(template);
    }

    @Override
    public ObjectTemplate update(
            UUID platform_id,
            UUID template_id,
            String name,
            String description,
            String parameter_types_json
    ) {
        ObjectTemplate template = getRequired(platform_id, template_id);
        template.update(name, description, parameter_types_json);
        return object_template_persistence_port.save(template);
    }

    @Override
    public void delete(UUID platform_id, UUID template_id) {
        getRequired(platform_id, template_id);
        object_template_persistence_port.deleteById(template_id);
    }

    @Override
    public List<ObjectTemplate> listByPlatform(UUID platform_id) {
        requirePlatform(platform_id);
        return object_template_persistence_port.findAllByPlatformId(platform_id);
    }

    @Override
    public ObjectTemplate get(UUID platform_id, UUID template_id) {
        return getRequired(platform_id, template_id);
    }

    public String serializeParameterTypes(Object parameter_types) {
        try {
            return object_mapper.writeValueAsString(parameter_types);
        } catch (JsonProcessingException exception) {
            throw new IllegalArgumentException("typesParametres invalides.");
        }
    }

    private ObjectTemplate getRequired(UUID platform_id, UUID template_id) {
        ObjectTemplate template = object_template_persistence_port.findById(template_id)
                .orElseThrow(() -> new IllegalArgumentException("Template introuvable: " + template_id));
        if (!template.platform_id().equals(platform_id)) {
            throw new IllegalArgumentException("Template non associé à la plateforme.");
        }
        return template;
    }

    private void requirePlatform(UUID platform_id) {
        platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + platform_id));
    }
}
