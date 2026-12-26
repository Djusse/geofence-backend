package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.DeviceModel;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDevice;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDeviceView;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/** Storage of connectors, sensor models and sensors. */
public interface DeviceManagerPersistencePort {

    void insertConnector(DeviceConnector connector);
    /** Updates the configuration only; the synchronisation state has its own methods. */
    void updateConnector(DeviceConnector connector);
    void deleteConnector(UUID id);
    List<DeviceConnector> findConnectors();
    Optional<DeviceConnector> findConnector(UUID id);
    Optional<DeviceConnector> findConnectorByReceptionToken(String token);
    List<UUID> findConnectorsToPoll(Instant now);
    void recordSync(UUID connector_id, Instant synced_at, String error, int failures, Instant next_poll_at);
    /** Brings the next reading forward, except while the connector is backing off after failures. */
    void pollSoon(UUID connector_id, Instant now);

    void insertModel(DeviceModel model);
    void updateModel(DeviceModel model);
    void deleteModel(UUID id);
    List<DeviceModel> findModels();
    Optional<DeviceModel> findModel(UUID id);

    void insertDevice(ManagedDevice device);
    void updateDevice(UUID id, String label, boolean enabled);
    void deleteDevice(UUID id);
    Optional<ManagedDevice> findDevice(UUID id);
    Optional<ManagedDevice> findDeviceByCode(String activation_code);
    Optional<ManagedDevice> findDeviceByObject(UUID object_id);
    /** Enabled sensors of a connector that are linked to an object. */
    List<ManagedDevice> findLinkedDevices(UUID connector_id);
    Set<String> findExternalIds(UUID connector_id);
    long countDevicesByModel(UUID model_id);
    List<ManagedDeviceView> searchDevices(DeviceFilter filter, int limit, int offset);
    long countDevices(DeviceFilter filter);

    /** Atomically links a free sensor to an object; {@code false} when someone else was faster. */
    boolean claimDevice(UUID id, UUID object_id, Instant now, Instant measures_from);
    void releaseDevice(UUID id, Instant now);
    /** The writes below are ignored once the sensor has moved to another object. */
    void saveParameterIds(UUID id, UUID object_id, Map<String, UUID> parameter_ids);
    void recordContact(UUID id, UUID object_id, Instant contact_at, Instant last_measure_at, Integer battery);
    void recordDeviceError(UUID id, UUID object_id, String error);

    /** @param status {@code stock}, {@code associe}, {@code erreur}, {@code desactive} or {@code null} */
    record DeviceFilter(UUID modelId, String status, String search) {
    }
}
