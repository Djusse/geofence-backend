package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.CircleZoneRule;
import com.yowyob.geofence.domain.model.PolygonZoneRule;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.GeospatialRulePersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for GEOSPATIAL parameter rules.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Component
public class GeospatialRulePersistenceAdapter implements GeospatialRulePersistencePort {

    private final CircleZoneRuleJpaRepository circleRepo;
    private final PolygonZoneRuleJpaRepository polygonRepo;
    private final PredefinedRouteJpaRepository routeRepo;
    private final GeospatialRulePersistenceMapper mapper;

    public GeospatialRulePersistenceAdapter(
            CircleZoneRuleJpaRepository circleRepo,
            PolygonZoneRuleJpaRepository polygonRepo,
            PredefinedRouteJpaRepository routeRepo,
            GeospatialRulePersistenceMapper mapper
    ) {
        this.circleRepo = circleRepo;
        this.polygonRepo = polygonRepo;
        this.routeRepo = routeRepo;
        this.mapper = mapper;
    }

    @Override
    public CircleZoneRule saveCircle(CircleZoneRule rule) {
        return mapper.toDomain(circleRepo.save(mapper.toEntity(rule)));
    }

    @Override
    public PolygonZoneRule savePolygon(PolygonZoneRule rule) {
        return mapper.toDomain(polygonRepo.save(mapper.toEntity(rule)));
    }

    @Override
    public PredefinedRoute saveRoute(PredefinedRoute rule) {
        return mapper.toDomain(routeRepo.save(mapper.toEntity(rule)));
    }

    @Override
    public List<CircleZoneRule> findAllCirclesByParameterId(UUID geospatialParameterId) {
        return circleRepo.findAllByGeospatialParameterId(geospatialParameterId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public List<PolygonZoneRule> findAllPolygonsByParameterId(UUID geospatialParameterId) {
        return polygonRepo.findAllByGeospatialParameterId(geospatialParameterId).stream()
                .map(mapper::toDomain)
                .toList();
    }

    @Override
    public Optional<CircleZoneRule> findCircleByParameterId(UUID geospatialParameterId) {
        return circleRepo.findFirstByGeospatialParameterId(geospatialParameterId).map(mapper::toDomain);
    }

    @Override
    public Optional<PolygonZoneRule> findPolygonByParameterId(UUID geospatialParameterId) {
        return polygonRepo.findFirstByGeospatialParameterId(geospatialParameterId).map(mapper::toDomain);
    }

    @Override
    public Optional<PredefinedRoute> findRouteByParameterId(UUID geospatialParameterId) {
        return routeRepo.findByGeospatialParameterId(geospatialParameterId).map(mapper::toDomain);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void deleteCircleByParameterId(UUID geospatialParameterId) {
        circleRepo.deleteByGeospatialParameterId(geospatialParameterId);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void deletePolygonByParameterId(UUID geospatialParameterId) {
        polygonRepo.deleteByGeospatialParameterId(geospatialParameterId);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void deleteRouteByParameterId(UUID geospatialParameterId) {
        routeRepo.deleteByGeospatialParameterId(geospatialParameterId);
    }
}
