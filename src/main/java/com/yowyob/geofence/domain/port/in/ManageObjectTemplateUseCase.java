package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.ObjectTemplate;

import java.util.List;
import java.util.UUID;

/**
 * CRUD for platform object templates.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface ManageObjectTemplateUseCase {

    ObjectTemplate create(UUID platform_id, String name, String description, String parameter_types_json);

    ObjectTemplate update(UUID platform_id, UUID template_id, String name, String description, String parameter_types_json);

    void delete(UUID platform_id, UUID template_id);

    List<ObjectTemplate> listByPlatform(UUID platform_id);

    ObjectTemplate get(UUID platform_id, UUID template_id);
}
