package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.CircleZoneRuleEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PolygonZoneRuleEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.PredefinedRouteEntity;
import org.springframework.stereotype.Component;

/**
 * Mapper between geospatial rule domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Component
public class GeospatialRulePersistenceMapper {

    public CircleZoneRuleEntity toEntity(CircleZoneRule d) {
        return new CircleZoneRuleEntity(
                d.id(), d.geospatialParameterId(), d.center(), d.radiusMeters(),
                d.zoneRuleType(), d.name(), d.createdAt(), d.updatedAt()
        );
    }

    public CircleZoneRule toDomain(CircleZoneRuleEntity e) {
        return new CircleZoneRule(
                e.getId(), e.getGeospatialParameterId(), e.getCenter(), e.getRadiusMeters(),
                e.getZoneRuleType(), e.getName(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    public PolygonZoneRuleEntity toEntity(PolygonZoneRule d) {
        return new PolygonZoneRuleEntity(
                d.id(), d.geospatialParameterId(), d.area(), d.zoneRuleType(), d.name(),
                d.createdAt(), d.updatedAt()
        );
    }

    public PolygonZoneRule toDomain(PolygonZoneRuleEntity e) {
        return new PolygonZoneRule(
                e.getId(), e.getGeospatialParameterId(), e.getArea(), e.getZoneRuleType(), e.getName(),
                e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    public PredefinedRouteEntity toEntity(PredefinedRoute d) {
        return new PredefinedRouteEntity(
                d.id(), d.geospatialParameterId(), d.name(), d.path(),
                d.toleranceMeters(), d.active(), d.createdAt(), d.updatedAt()
        );
    }

    public PredefinedRoute toDomain(PredefinedRouteEntity e) {
        return new PredefinedRoute(
                e.getId(), e.getGeospatialParameterId(), e.getName(), e.getPath(),
                e.getToleranceMeters(), e.isActive(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }
}
