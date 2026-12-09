package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.GeospatialRuleConfiguration;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import com.yowyob.geofence.domain.port.in.ManageGeospatialParameterRulesUseCase;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Application service managing GEOSPATIAL parameter rules.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Service
@Transactional
public class GeospatialParameterRuleService implements ManageGeospatialParameterRulesUseCase {

    private final ParameterRuleSupport support;
    private final GeospatialRulePersistencePort persistence;

    public GeospatialParameterRuleService(
            ParameterRuleSupport support,
            GeospatialRulePersistencePort persistence
    ) {
        this.support = support;
        this.persistence = persistence;
    }

    @Override
    @Transactional(readOnly = true)
    public GeospatialRuleConfiguration getRules(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        return new GeospatialRuleConfiguration(
                persistence.findCircleByParameterId(parameterId).orElse(null),
                persistence.findPolygonByParameterId(parameterId).orElse(null),
                persistence.findRouteByParameterId(parameterId).orElse(null)
        );
    }

    @Override
    public CircleZoneRule setCircleZone(
            UUID platformId, UUID objectId, UUID parameterId,
            Point center, int radiusMeters, ZoneRuleType zoneRuleType
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        persistence.deleteCircleByParameterId(parameterId);
        return persistence.saveCircle(CircleZoneRule.create(parameterId, center, radiusMeters, zoneRuleType));
    }

    @Override
    public PolygonZoneRule setPolygonZone(
            UUID platformId, UUID objectId, UUID parameterId,
            Polygon area, ZoneRuleType zoneRuleType
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        persistence.deletePolygonByParameterId(parameterId);
        return persistence.savePolygon(PolygonZoneRule.create(parameterId, area, zoneRuleType));
    }

    @Override
    public CircleZoneRule addCircleZone(
            UUID platformId, UUID objectId, UUID parameterId,
            Point center, int radiusMeters, ZoneRuleType zoneRuleType, String name
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        CircleZoneRule rule = CircleZoneRule.create(parameterId, center, radiusMeters, zoneRuleType);
        return persistence.saveCircle(rule);
    }

    @Override
    public PolygonZoneRule addPolygonZone(
            UUID platformId, UUID objectId, UUID parameterId,
            Polygon area, ZoneRuleType zoneRuleType, String name
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        PolygonZoneRule rule = PolygonZoneRule.create(parameterId, area, zoneRuleType);
        return persistence.savePolygon(rule);
    }

    @Override
    public PredefinedRoute setRoute(
            UUID platformId, UUID objectId, UUID parameterId,
            String name, LineString path, int toleranceMeters, boolean active
    ) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        persistence.deleteRouteByParameterId(parameterId);
        return persistence.saveRoute(PredefinedRoute.create(parameterId, name, path, toleranceMeters, active));
    }

    @Override
    public void deleteCircleZone(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        persistence.deleteCircleByParameterId(parameterId);
    }

    @Override
    public void deletePolygonZone(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        persistence.deletePolygonByParameterId(parameterId);
    }

    @Override
    public void deleteRoute(UUID platformId, UUID objectId, UUID parameterId) {
        support.requireActiveParameterOfType(platformId, objectId, parameterId, ParameterType.GEOSPATIAL);
        persistence.deleteRouteByParameterId(parameterId);
    }
}
