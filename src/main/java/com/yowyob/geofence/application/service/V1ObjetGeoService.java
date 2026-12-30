package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.service.support.GeoMath;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PredefinedRoute;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.GeospatialRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.EstimationETAV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.HistoriqueTrajetV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LigneGeoJsonV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.MesureGeospatialeV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PointGeoJsonV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PointHistoriqueV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PositionObjetV1;
import org.locationtech.jts.geom.Point;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Geospatial queries for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1ObjetGeoService {

    private static final double DEFAULT_SPEED_KMH = 30.0;
    private static final Duration SPEED_WINDOW = Duration.ofMinutes(30);
    /** Below this distance, two positions only differ by the GPS noise of a still object. */
    private static final double MIN_MOVE_METERS = 10.0;

    private final ManagePlatformObjectUseCase manage_platform_object_use_case;
    private final ParameterPersistencePort parameter_persistence_port;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;
    private final GeospatialRulePersistencePort geospatial_rule_persistence_port;

    public V1ObjetGeoService(
            ManagePlatformObjectUseCase manage_platform_object_use_case,
            ParameterPersistencePort parameter_persistence_port,
            ParameterMeasurementPersistencePort measurement_persistence_port,
            GeospatialRulePersistencePort geospatial_rule_persistence_port
    ) {
        this.manage_platform_object_use_case = manage_platform_object_use_case;
        this.parameter_persistence_port = parameter_persistence_port;
        this.measurement_persistence_port = measurement_persistence_port;
        this.geospatial_rule_persistence_port = geospatial_rule_persistence_port;
    }

    public PositionObjetV1 getPosition(UUID platform_id, UUID object_id, UUID parametre_id) {
        requireObject(platform_id, object_id);
        ObjectParameter parameter = requireGeospatialParameter(object_id, parametre_id);
        ParameterMeasurement latest = measurement_persistence_port.findLatestByParameterId(parameter.id())
                .filter(measurement -> measurement.geoPoint() != null)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Aucune position connue pour cet objet."
                ));
        return new PositionObjetV1(
                parameter.id(),
                object_id,
                toMesureGeospatiale(latest),
                latest.recordedAt()
        );
    }

    public HistoriqueTrajetV1 getHistorique(
            UUID platform_id,
            UUID object_id,
            UUID parametre_id,
            Instant date_debut,
            Instant date_fin
    ) {
        requireObject(platform_id, object_id);
        ObjectParameter parameter = requireGeospatialParameter(object_id, parametre_id);
        List<ParameterMeasurement> measurements = moves(parameter.id(), date_debut, date_fin);

        List<PointHistoriqueV1> points = measurements.stream()
                .map(measurement -> new PointHistoriqueV1(toPointGeoJson(measurement.geoPoint()), measurement.recordedAt()))
                .toList();

        List<List<Double>> coordinates = points.stream()
                .map(point -> point.position().coordinates())
                .toList();

        return new HistoriqueTrajetV1(
                parameter.id(),
                object_id,
                new LigneGeoJsonV1("LineString", coordinates),
                points
        );
    }

    public EstimationETAV1 computeEta(UUID platform_id, UUID object_id, UUID parametre_id) {
        requireObject(platform_id, object_id);
        ObjectParameter parameter = requireGeospatialParameter(object_id, parametre_id);
        ParameterMeasurement latest = measurement_persistence_port.findLatestByParameterId(parameter.id())
                .filter(measurement -> measurement.geoPoint() != null)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Aucune position connue pour cet objet."
                ));

        PredefinedRoute route = geospatial_rule_persistence_port.findRouteByParameterId(parameter.id())
                .filter(PredefinedRoute::active)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND, "Aucun trajet prédéfini actif pour ce paramètre."
                ));

        Point current = latest.geoPoint();
        double distance_metres = GeoMath.remainingDistanceAlongLineMeters(current, route.path());
        SpeedEstimate speed = estimateAverageSpeed(parameter.id(), latest.recordedAt());
        double duration_hours = distance_metres / 1000.0 / speed.speed_kmh();
        Instant arrival = latest.recordedAt().plusSeconds(Math.round(duration_hours * 3600));

        return new EstimationETAV1(
                route.name(),
                distance_metres,
                speed.speed_kmh(),
                arrival,
                speed.confidence(),
                Instant.now()
        );
    }

    private PlatformObject requireObject(UUID platform_id, UUID object_id) {
        return manage_platform_object_use_case.getObject(platform_id, object_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Objet introuvable."));
    }

    private ObjectParameter requireGeospatialParameter(UUID object_id, UUID parametre_id) {
        if (parametre_id != null) {
            return parameter_persistence_port.findById(parametre_id)
                    .filter(parameter -> parameter.object_id().equals(object_id))
                    .filter(parameter -> parameter.parameter_type() == ParameterType.GEOSPATIAL)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Paramètre géospatial introuvable."));
        }
        List<ObjectParameter> parameters = parameter_persistence_port.findAllByObjectIdAndType(
                object_id, ParameterType.GEOSPATIAL
        );
        if (parameters.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Aucun paramètre géospatial pour cet objet.");
        }
        return parameters.get(0);
    }

    private static MesureGeospatialeV1 toMesureGeospatiale(ParameterMeasurement measurement) {
        return new MesureGeospatialeV1(toPointGeoJson(measurement.geoPoint()), null, null, null, null);
    }

    private static PointGeoJsonV1 toPointGeoJson(Point point) {
        return new PointGeoJsonV1("Point", List.of(point.getX(), point.getY()));
    }

    /** Positions of a period, oldest first, without the ones recorded while the object stood still. */
    private List<ParameterMeasurement> moves(UUID parameter_id, Instant from, Instant to) {
        List<ParameterMeasurement> moves = new ArrayList<>();
        for (ParameterMeasurement measurement : measurement_persistence_port.findByParameterIdBetween(parameter_id, from, to)) {
            if (measurement.geoPoint() != null && (moves.isEmpty() || GeoMath.haversineMeters(
                    moves.getLast().geoPoint(), measurement.geoPoint()) >= MIN_MOVE_METERS)) {
                moves.add(measurement);
            }
        }
        return moves;
    }

    private SpeedEstimate estimateAverageSpeed(UUID parameter_id, Instant reference_time) {
        List<ParameterMeasurement> recent = moves(parameter_id, reference_time.minus(SPEED_WINDOW), reference_time);

        if (recent.size() < 2) {
            return new SpeedEstimate(DEFAULT_SPEED_KMH, 0.3);
        }

        List<Double> speeds = new ArrayList<>();
        for (int index = 1; index < recent.size(); index++) {
            ParameterMeasurement previous = recent.get(index - 1);
            ParameterMeasurement current = recent.get(index);
            double distance = GeoMath.haversineMeters(previous.geoPoint(), current.geoPoint());
            double hours = Duration.between(previous.recordedAt(), current.recordedAt()).toMillis() / 3_600_000.0;
            if (hours <= 0.0) {
                continue;
            }
            double speed_kmh = (distance / 1000.0) / hours;
            if (speed_kmh >= 1.0 && speed_kmh <= 200.0) {
                speeds.add(speed_kmh);
            }
        }

        if (speeds.isEmpty()) {
            return new SpeedEstimate(DEFAULT_SPEED_KMH, 0.3);
        }

        double average = speeds.stream().mapToDouble(Double::doubleValue).average().orElse(DEFAULT_SPEED_KMH);
        double confidence = Math.min(0.9, 0.4 + speeds.size() * 0.1);
        return new SpeedEstimate(average, confidence);
    }

    private record SpeedEstimate(double speed_kmh, double confidence) {
    }
}
