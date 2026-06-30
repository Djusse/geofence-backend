package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.ObjectTemplate;
import com.yowyob.geofence.domain.port.out.ObjectTemplatePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.ObjectTemplatePersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter for object templates.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Component
public class ObjectTemplatePersistenceAdapter implements ObjectTemplatePersistencePort {

    private final ObjectTemplateJpaRepository object_template_jpa_repository;
    private final ObjectTemplatePersistenceMapper object_template_persistence_mapper;

    public ObjectTemplatePersistenceAdapter(
            ObjectTemplateJpaRepository object_template_jpa_repository,
            ObjectTemplatePersistenceMapper object_template_persistence_mapper
    ) {
        this.object_template_jpa_repository = object_template_jpa_repository;
        this.object_template_persistence_mapper = object_template_persistence_mapper;
    }

    @Override
    public ObjectTemplate save(ObjectTemplate template) {
        return object_template_persistence_mapper.toDomain(
                object_template_jpa_repository.save(object_template_persistence_mapper.toEntity(template))
        );
    }

    @Override
    public Optional<ObjectTemplate> findById(UUID id) {
        return object_template_jpa_repository.findById(id).map(object_template_persistence_mapper::toDomain);
    }

    @Override
    public List<ObjectTemplate> findAllByPlatformId(UUID platform_id) {
        return object_template_jpa_repository.findAllByPlatformId(platform_id).stream()
                .map(object_template_persistence_mapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public void deleteById(UUID id) {
        object_template_jpa_repository.deleteById(id);
    }
}
