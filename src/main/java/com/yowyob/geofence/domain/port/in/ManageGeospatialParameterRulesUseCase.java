package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.GeospatialRuleConfiguration;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.model.ZoneRuleType;
import org.locationtech.jts.geom.LineString;
import org.locationtech.jts.geom.Point;
import org.locationtech.jts.geom.Polygon;

import java.util.UUID;

/**
 * Input port for managing GEOSPATIAL parameter rules.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public interface ManageGeospatialParameterRulesUseCase {

    GeospatialRuleConfiguration getRules(UUID platformId, UUID objectId, UUID parameterId);

    CircleZoneRule setCircleZone(
            UUID platformId, UUID objectId, UUID parameterId,
            Point center, int radiusMeters, ZoneRuleType zoneRuleType
    );

    PolygonZoneRule setPolygonZone(
            UUID platformId, UUID objectId, UUID parameterId,
            Polygon area, ZoneRuleType zoneRuleType
    );

    PredefinedRoute setRoute(
            UUID platformId, UUID objectId, UUID parameterId,
            String name, LineString path, int toleranceMeters, boolean active
    );

    void deleteCircleZone(UUID platformId, UUID objectId, UUID parameterId);
    void deletePolygonZone(UUID platformId, UUID objectId, UUID parameterId);
    void deleteRoute(UUID platformId, UUID objectId, UUID parameterId);
}
