package com.yowyob.geofence.application.service.devicemanager;

import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.VendorApiException;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.DeviceModel;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDevice;
import com.yowyob.geofence.domain.model.devicemanager.SensorReading;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.VendorApiPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Brings the sensors' measurements into the usual ingestion pipeline (storage, rules, alerts),
 * whether we query the manufacturer or it pushes its data to us.
 */
@Service
public class DeviceCollectService {

    private static final Logger log = LoggerFactory.getLogger(DeviceCollectService.class);
    /** The rest of a long backlog is read by the following cycles. */
    private static final int MAX_READINGS_PER_CYCLE = 200;
    private static final long MAX_BACKOFF_SECONDS = 3600;

    private final DeviceManagerPersistencePort persistence;
    private final VendorApiPort vendor_api;
    private final DeviceParameterProvisioner provisioner;
    private final IngestMeasurementsUseCase ingestion;
    private final PlatformObjectPersistencePort objects;
    private final Set<UUID> running = ConcurrentHashMap.newKeySet();

    public DeviceCollectService(
            DeviceManagerPersistencePort persistence,
            VendorApiPort vendor_api,
            DeviceParameterProvisioner provisioner,
            IngestMeasurementsUseCase ingestion,
            PlatformObjectPersistencePort objects
    ) {
        this.persistence = persistence;
        this.vendor_api = vendor_api;
        this.provisioner = provisioner;
        this.ingestion = ingestion;
        this.objects = objects;
    }

    /**
     * Reads every linked sensor of a connector and plans the next reading.
     *
     * @return number of readings ingested, or -1 when a reading was already under way
     */
    public int collect(UUID connector_id) {
        if (!running.add(connector_id)) {
            return -1;
        }
        try {
            DeviceConnector connector = persistence.findConnector(connector_id).orElse(null);
            if (connector == null || !connector.active() || connector.mode() != DeviceConnector.Mode.PULL) {
                return 0;
            }
            return collect(connector);
        } finally {
            running.remove(connector_id);
        }
    }

    private int collect(DeviceConnector connector) {
        String error = null;
        int ingested = 0;
        try {
            ingested = readAll(connector);
        } catch (VendorApiException e) {
            error = e.getMessage();
        } catch (RuntimeException e) {
            log.error("Sensor reading failed for connector {}", connector.id(), e);
            error = "Lecture interrompue par une erreur interne.";
        }
        Instant now = Instant.now();
        int failures = error == null ? 0 : connector.consecutiveFailures() + 1;
        long delay = connector.pollIntervalSeconds();
        if (failures > 1) {
            // Back off, but never read more often than planned.
            delay = Math.max(delay, Math.min(MAX_BACKOFF_SECONDS, delay << Math.min(failures - 1, 6)));
        }
        persistence.recordSync(connector.id(), error == null ? now : null, error, failures, now.plusSeconds(delay));
        return ingested;
    }

    private int readAll(DeviceConnector connector) {
        List<ManagedDevice> sensors = persistence.findLinkedDevices(connector.id());
        Map<UUID, DeviceModel> models = new HashMap<>();
        Object shared = null;
        int ingested = 0;
        for (ManagedDevice sensor : sensors) {
            DeviceModel model = models.computeIfAbsent(sensor.modelId(), id -> persistence.findModel(id).orElseThrow());
            try {
                Object payload;
                if (connector.settings().sharedDataCall()) {
                    if (shared == null) {
                        shared = vendor_api.get(connector, connector.settings().dataPath(), null, null).body();
                    }
                    payload = shared;
                } else {
                    payload = vendor_api.get(connector, connector.settings().dataPath(),
                            sensor.externalId(), sensor.lastMeasureAt()).body();
                }
                ingested += ingest(connector, model, sensor,
                        VendorPayloadParser.recordsOf(connector.settings(), payload, sensor.externalId()));
            } catch (VendorApiException e) {
                // One unknown sensor must not stop the others; any other failure concerns the account.
                if (e.kind() != VendorApiException.Kind.NOT_FOUND || connector.settings().sharedDataCall()) {
                    throw e;
                }
                persistence.recordDeviceError(sensor.id(), sensor.objectId(), e.getMessage());
            }
        }
        return ingested;
    }

    /**
     * Handles data pushed by a manufacturer.
     *
     * @return number of readings ingested
     */
    public int receive(DeviceConnector connector, Object payload) {
        int ingested = 0;
        Map<UUID, DeviceModel> models = new HashMap<>();
        for (ManagedDevice sensor : persistence.findLinkedDevices(connector.id())) {
            DeviceModel model = models.computeIfAbsent(sensor.modelId(), id -> persistence.findModel(id).orElseThrow());
            List<Object> records = VendorPayloadParser.recordsOf(connector.settings(), payload, sensor.externalId());
            if (!records.isEmpty()) {
                ingested += ingest(connector, model, sensor, records);
            }
        }
        persistence.recordSync(connector.id(), Instant.now(), null, 0, connector.nextPollAt());
        return ingested;
    }

    private int ingest(DeviceConnector connector, DeviceModel model, ManagedDevice sensor, List<Object> records) {
        List<SensorReading> readings = VendorPayloadParser
                .readings(connector.settings(), model.measures(), model.batteryPath(), records).stream()
                .filter(r -> r.timestamp() == null || sensor.lastMeasureAt() == null
                        || r.timestamp().isAfter(sensor.lastMeasureAt()))
                .limit(MAX_READINGS_PER_CYCLE)
                .toList();
        if (readings.isEmpty()) {
            return 0;
        }
        UUID object_id = sensor.objectId();
        PlatformObject object = objects.findById(object_id).orElse(null);
        if (object == null) {
            return 0;
        }

        int ingested = 0;
        Instant last = null;
        Integer battery = null;
        String error = null;
        try {
            Map<String, String> names = provisioner.provision(object.platform_id(), object_id, sensor, model).names();
            for (SensorReading reading : readings) {
                Map<String, Object> values = new HashMap<>();
                reading.values().forEach((key, value) -> {
                    if (names.containsKey(key)) {
                        values.put(names.get(key), value);
                    }
                });
                Instant now = Instant.now();
                if (!values.isEmpty()) {
                    // A sensor whose clock runs ahead must not create measurements in the future.
                    Instant at = reading.timestamp() == null || reading.timestamp().isAfter(now) ? now : reading.timestamp();
                    ingestion.ingest(object_id, values, at);
                    ingested++;
                }
                last = reading.timestamp() == null ? last : reading.timestamp();
                battery = reading.battery() == null ? battery : reading.battery();
            }
            if (readings.stream().allMatch(reading -> reading.values().isEmpty())) {
                error = "Des données sont reçues, mais aucune mesure du modèle n'y a été trouvée.";
            }
        } catch (InactivePlatformObjectException e) {
            error = "L'objet associé est inactif : ses mesures ne sont pas enregistrées.";
        }
        persistence.recordContact(sensor.id(), object_id, Instant.now(), last, battery);
        if (error != null) {
            persistence.recordDeviceError(sensor.id(), object_id, error);
        }
        return ingested;
    }
}
