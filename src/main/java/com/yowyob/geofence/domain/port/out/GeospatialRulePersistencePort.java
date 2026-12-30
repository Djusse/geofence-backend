package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PredefinedRoute;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Output port for GEOSPATIAL parameter rule persistence.
 *
 * <p>A geospatial parameter can carry several circle zones and several polygon zones
 * (migration V25 removed the former one-zone-per-parameter unique constraints), hence the
 * list-oriented finders below. The single-value finders are kept for the callers that only
 * need one representative zone.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
public interface GeospatialRulePersistencePort {

    CircleZoneRule saveCircle(CircleZoneRule rule);
    PolygonZoneRule savePolygon(PolygonZoneRule rule);
    PredefinedRoute saveRoute(PredefinedRoute rule);

    List<CircleZoneRule> findAllCirclesByParameterId(UUID geospatialParameterId);
    List<PolygonZoneRule> findAllPolygonsByParameterId(UUID geospatialParameterId);

    Optional<CircleZoneRule> findCircleByParameterId(UUID geospatialParameterId);
    Optional<PolygonZoneRule> findPolygonByParameterId(UUID geospatialParameterId);
    Optional<PredefinedRoute> findRouteByParameterId(UUID geospatialParameterId);

    void deleteCircleByParameterId(UUID geospatialParameterId);
    void deletePolygonByParameterId(UUID geospatialParameterId);
    void deleteRouteByParameterId(UUID geospatialParameterId);
}
