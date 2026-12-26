package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.DeserializationFeature;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorAuth;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorSettings;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.DeviceModel;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDevice;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDeviceView;
import com.yowyob.geofence.domain.model.devicemanager.ModelMeasure;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.vendor.SecretCipher;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * JDBC storage of the sensor manager. Plain SQL is deliberate: background readings and
 * activations touch the same rows at the same time, so each write updates only its own columns.
 */
@Component
public class DeviceManagerPersistenceAdapter implements DeviceManagerPersistencePort {

    private static final int MAX_ERROR = 500;
    private static final String DEVICE_FILTER = """
             FROM managed_devices d
             JOIN device_models m ON m.id = d.model_id
             JOIN device_connectors c ON c.id = m.connector_id
             LEFT JOIN platform_objects o ON o.id = d.object_id
             LEFT JOIN platforms p ON p.id = o.platform_id
             WHERE (CAST(:model AS UUID) IS NULL OR d.model_id = :model)
               AND (CAST(:status AS VARCHAR) IS NULL
                    OR (:status = 'stock' AND d.enabled AND d.object_id IS NULL)
                    OR (:status = 'associe' AND d.enabled AND d.object_id IS NOT NULL)
                    OR (:status = 'erreur' AND d.enabled AND d.object_id IS NOT NULL AND d.last_error IS NOT NULL)
                    OR (:status = 'desactive' AND NOT d.enabled))
               AND (CAST(:search AS VARCHAR) IS NULL
                    OR LOWER(d.external_id) LIKE :search OR LOWER(d.label) LIKE :search
                    OR LOWER(d.activation_code) LIKE :search OR LOWER(o.name) LIKE :search)
            """;

    private final JdbcClient jdbc;
    private final SecretCipher cipher;
    private final ObjectMapper json = new ObjectMapper()
            .configure(DeserializationFeature.FAIL_ON_UNKNOWN_PROPERTIES, false);

    public DeviceManagerPersistenceAdapter(JdbcClient jdbc, SecretCipher cipher) {
        this.jdbc = jdbc;
        this.cipher = cipher;
    }

    // ------------------------------------------------------------------ connectors

    @Override
    public void insertConnector(DeviceConnector c) {
        jdbc.sql("""
                INSERT INTO device_connectors (id, name, mode, base_url, settings, auth_encrypted,
                    poll_interval_seconds, active, reception_token, next_poll_at, created_at, updated_at)
                VALUES (:id, :name, :mode, :url, :settings, :auth, :interval, :active, :token, :next, :created, :updated)
                """)
                .param("id", c.id()).param("name", c.name()).param("mode", c.mode().name())
                .param("url", c.baseUrl()).param("settings", write(c.settings()))
                .param("auth", cipher.encrypt(write(c.auth())))
                .param("interval", c.pollIntervalSeconds()).param("active", c.active())
                .param("token", c.receptionToken()).param("next", ts(c.nextPollAt()))
                .param("created", ts(c.createdAt())).param("updated", ts(c.updatedAt()))
                .update();
    }

    @Override
    public void updateConnector(DeviceConnector c) {
        jdbc.sql("""
                UPDATE device_connectors SET name = :name, mode = :mode, base_url = :url, settings = :settings,
                    auth_encrypted = :auth, poll_interval_seconds = :interval, active = :active,
                    reception_token = :token, last_error = NULL, consecutive_failures = 0,
                    next_poll_at = :updated, updated_at = :updated
                WHERE id = :id
                """)
                .param("id", c.id()).param("name", c.name()).param("mode", c.mode().name())
                .param("url", c.baseUrl()).param("settings", write(c.settings()))
                .param("auth", cipher.encrypt(write(c.auth())))
                .param("interval", c.pollIntervalSeconds()).param("active", c.active())
                .param("token", c.receptionToken()).param("updated", ts(c.updatedAt()))
                .update();
    }

    @Override
    public void deleteConnector(UUID id) {
        jdbc.sql("DELETE FROM device_connectors WHERE id = :id").param("id", id).update();
    }

    @Override
    public List<DeviceConnector> findConnectors() {
        return jdbc.sql("SELECT * FROM device_connectors ORDER BY name, created_at").query(this::connector).list();
    }

    @Override
    public Optional<DeviceConnector> findConnector(UUID id) {
        return jdbc.sql("SELECT * FROM device_connectors WHERE id = :id").param("id", id)
                .query(this::connector).optional();
    }

    @Override
    public Optional<DeviceConnector> findConnectorByReceptionToken(String token) {
        return jdbc.sql("SELECT * FROM device_connectors WHERE reception_token = :token").param("token", token)
                .query(this::connector).optional();
    }

    @Override
    public List<UUID> findConnectorsToPoll(Instant now) {
        return jdbc.sql("""
                SELECT id FROM device_connectors c
                WHERE active AND mode = 'PULL' AND next_poll_at <= :now
                  AND EXISTS (SELECT 1 FROM managed_devices d JOIN device_models m ON m.id = d.model_id
                              WHERE m.connector_id = c.id AND d.enabled AND d.object_id IS NOT NULL)
                ORDER BY next_poll_at
                """).param("now", ts(now)).query(UUID.class).list();
    }

    @Override
    public void recordSync(UUID connector_id, Instant synced_at, String error, int failures, Instant next_poll_at) {
        jdbc.sql("""
                UPDATE device_connectors SET last_sync_at = COALESCE(CAST(:synced AS TIMESTAMPTZ), last_sync_at),
                    last_error = :error, consecutive_failures = :failures, next_poll_at = :next
                WHERE id = :id
                """)
                .param("id", connector_id).param("synced", ts(synced_at)).param("error", cut(error))
                .param("failures", failures).param("next", ts(next_poll_at)).update();
    }

    @Override
    public void pollSoon(UUID connector_id, Instant now) {
        jdbc.sql("UPDATE device_connectors SET next_poll_at = :now WHERE id = :id AND consecutive_failures = 0")
                .param("id", connector_id).param("now", ts(now)).update();
    }

    // ------------------------------------------------------------------ models

    @Override
    public void insertModel(DeviceModel m) {
        jdbc.sql("""
                INSERT INTO device_models (id, connector_id, name, manufacturer, measures, battery_path, created_at, updated_at)
                VALUES (:id, :connector, :name, :manufacturer, :measures, :battery, :created, :updated)
                """)
                .param("id", m.id()).param("connector", m.connectorId()).param("name", m.name())
                .param("manufacturer", m.manufacturer()).param("measures", write(m.measures()))
                .param("battery", m.batteryPath()).param("created", ts(m.createdAt())).param("updated", ts(m.updatedAt()))
                .update();
    }

    @Override
    public void updateModel(DeviceModel m) {
        jdbc.sql("""
                UPDATE device_models SET connector_id = :connector, name = :name, manufacturer = :manufacturer,
                    measures = :measures, battery_path = :battery, updated_at = :updated
                WHERE id = :id
                """)
                .param("id", m.id()).param("connector", m.connectorId()).param("name", m.name())
                .param("manufacturer", m.manufacturer()).param("measures", write(m.measures()))
                .param("battery", m.batteryPath()).param("updated", ts(m.updatedAt()))
                .update();
    }

    @Override
    public void deleteModel(UUID id) {
        jdbc.sql("DELETE FROM device_models WHERE id = :id").param("id", id).update();
    }

    @Override
    public List<DeviceModel> findModels() {
        return jdbc.sql("SELECT * FROM device_models ORDER BY name, created_at").query(this::model).list();
    }

    @Override
    public Optional<DeviceModel> findModel(UUID id) {
        return jdbc.sql("SELECT * FROM device_models WHERE id = :id").param("id", id).query(this::model).optional();
    }

    // ------------------------------------------------------------------ devices

    @Override
    public void insertDevice(ManagedDevice d) {
        jdbc.sql("""
                INSERT INTO managed_devices (id, model_id, external_id, label, activation_code, enabled, created_at)
                VALUES (:id, :model, :external, :label, :code, :enabled, :created)
                """)
                .param("id", d.id()).param("model", d.modelId()).param("external", d.externalId())
                .param("label", d.label()).param("code", d.activationCode()).param("enabled", d.enabled())
                .param("created", ts(d.createdAt())).update();
    }

    @Override
    public void updateDevice(UUID id, String label, boolean enabled) {
        jdbc.sql("UPDATE managed_devices SET label = :label, enabled = :enabled WHERE id = :id")
                .param("id", id).param("label", label).param("enabled", enabled).update();
    }

    @Override
    public void deleteDevice(UUID id) {
        jdbc.sql("DELETE FROM managed_devices WHERE id = :id").param("id", id).update();
    }

    @Override
    public Optional<ManagedDevice> findDevice(UUID id) {
        return jdbc.sql("SELECT * FROM managed_devices WHERE id = :id").param("id", id).query(this::device).optional();
    }

    @Override
    public Optional<ManagedDevice> findDeviceByCode(String activation_code) {
        return jdbc.sql("SELECT * FROM managed_devices WHERE activation_code = :code").param("code", activation_code)
                .query(this::device).optional();
    }

    @Override
    public Optional<ManagedDevice> findDeviceByObject(UUID object_id) {
        return jdbc.sql("SELECT * FROM managed_devices WHERE object_id = :id").param("id", object_id)
                .query(this::device).optional();
    }

    @Override
    public List<ManagedDevice> findLinkedDevices(UUID connector_id) {
        return jdbc.sql("""
                SELECT d.* FROM managed_devices d JOIN device_models m ON m.id = d.model_id
                WHERE m.connector_id = :id AND d.enabled AND d.object_id IS NOT NULL
                ORDER BY d.last_contact_at NULLS FIRST
                """).param("id", connector_id).query(this::device).list();
    }

    @Override
    public Set<String> findExternalIds(UUID connector_id) {
        return new HashSet<>(jdbc.sql("""
                SELECT d.external_id FROM managed_devices d JOIN device_models m ON m.id = d.model_id
                WHERE m.connector_id = :id
                """).param("id", connector_id).query(String.class).list());
    }

    @Override
    public long countDevicesByModel(UUID model_id) {
        return jdbc.sql("SELECT COUNT(*) FROM managed_devices WHERE model_id = :id").param("id", model_id)
                .query(Long.class).single();
    }

    @Override
    public List<ManagedDeviceView> searchDevices(DeviceFilter filter, int limit, int offset) {
        return filtered("""
                SELECT d.*, m.name AS model_name, c.name AS connector_name, c.poll_interval_seconds,
                       o.name AS object_name, p.name AS platform_name
                """ + DEVICE_FILTER + " ORDER BY d.created_at DESC, d.external_id LIMIT :limit OFFSET :offset", filter)
                .param("limit", limit).param("offset", offset)
                .query((rs, row) -> new ManagedDeviceView(
                        device(rs, row), rs.getString("model_name"), rs.getString("connector_name"),
                        rs.getInt("poll_interval_seconds"), rs.getString("object_name"), rs.getString("platform_name")
                )).list();
    }

    @Override
    public long countDevices(DeviceFilter filter) {
        return filtered("SELECT COUNT(*)" + DEVICE_FILTER, filter).query(Long.class).single();
    }

    private JdbcClient.StatementSpec filtered(String sql, DeviceFilter filter) {
        String search = filter.search() == null || filter.search().isBlank()
                ? null
                : "%" + filter.search().trim().toLowerCase(java.util.Locale.ROOT)
                        .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return jdbc.sql(sql).param("model", filter.modelId(), java.sql.Types.OTHER)
                .param("status", filter.status(), java.sql.Types.VARCHAR)
                .param("search", search, java.sql.Types.VARCHAR);
    }

    @Override
    public boolean claimDevice(UUID id, UUID object_id, Instant now, Instant measures_from) {
        return jdbc.sql("""
                UPDATE managed_devices SET object_id = :object, activated_at = :now, parameter_ids = '{}',
                    last_contact_at = NULL, last_error = NULL, battery = NULL,
                    last_measure_at = GREATEST(CAST(:from AS TIMESTAMPTZ), released_at, last_measure_at)
                WHERE id = :id AND object_id IS NULL AND enabled
                """)
                .param("id", id).param("object", object_id).param("now", ts(now)).param("from", ts(measures_from))
                .update() == 1;
    }

    @Override
    public void releaseDevice(UUID id, Instant now) {
        jdbc.sql("""
                UPDATE managed_devices SET object_id = NULL, released_at = :now, parameter_ids = '{}',
                    activated_at = NULL, last_error = NULL
                WHERE id = :id AND object_id IS NOT NULL
                """).param("id", id).param("now", ts(now)).update();
    }

    @Override
    public void saveParameterIds(UUID id, UUID object_id, Map<String, UUID> parameter_ids) {
        jdbc.sql("UPDATE managed_devices SET parameter_ids = :ids WHERE id = :id AND object_id = :object")
                .param("id", id).param("object", object_id).param("ids", write(parameter_ids)).update();
    }

    @Override
    public void recordContact(UUID id, UUID object_id, Instant contact_at, Instant last_measure_at, Integer battery) {
        jdbc.sql("""
                UPDATE managed_devices SET last_contact_at = :contact, last_error = NULL,
                    last_measure_at = GREATEST(last_measure_at, CAST(:measure AS TIMESTAMPTZ)),
                    battery = COALESCE(CAST(:battery AS INTEGER), battery)
                WHERE id = :id AND object_id = :object
                """)
                .param("id", id).param("object", object_id).param("contact", ts(contact_at))
                .param("measure", ts(last_measure_at)).param("battery", battery).update();
    }

    @Override
    public void recordDeviceError(UUID id, UUID object_id, String error) {
        jdbc.sql("UPDATE managed_devices SET last_error = :error WHERE id = :id AND object_id = :object")
                .param("id", id).param("object", object_id).param("error", cut(error)).update();
    }

    // ------------------------------------------------------------------ mapping

    private DeviceConnector connector(ResultSet rs, int row) throws SQLException {
        String auth = cipher.decrypt(rs.getString("auth_encrypted"));
        return new DeviceConnector(
                rs.getObject("id", UUID.class), rs.getString("name"),
                DeviceConnector.Mode.valueOf(rs.getString("mode")), rs.getString("base_url"),
                read(rs.getString("settings"), new TypeReference<ConnectorSettings>() { }),
                // null = encrypted with a previous key: the credentials must be entered again.
                auth == null ? null : read(auth, new TypeReference<ConnectorAuth>() { }),
                rs.getInt("poll_interval_seconds"), rs.getBoolean("active"), rs.getString("reception_token"),
                instant(rs, "last_sync_at"), rs.getString("last_error"), rs.getInt("consecutive_failures"),
                instant(rs, "next_poll_at"), instant(rs, "created_at"), instant(rs, "updated_at")
        );
    }

    private DeviceModel model(ResultSet rs, int row) throws SQLException {
        return new DeviceModel(
                rs.getObject("id", UUID.class), rs.getObject("connector_id", UUID.class), rs.getString("name"),
                rs.getString("manufacturer"), read(rs.getString("measures"), new TypeReference<List<ModelMeasure>>() { }),
                rs.getString("battery_path"), instant(rs, "created_at"), instant(rs, "updated_at")
        );
    }

    private ManagedDevice device(ResultSet rs, int row) throws SQLException {
        return new ManagedDevice(
                rs.getObject("id", UUID.class), rs.getObject("model_id", UUID.class), rs.getString("external_id"),
                rs.getString("label"), rs.getString("activation_code"), rs.getBoolean("enabled"),
                rs.getObject("object_id", UUID.class),
                read(rs.getString("parameter_ids"), new TypeReference<Map<String, UUID>>() { }),
                instant(rs, "activated_at"), instant(rs, "last_contact_at"), instant(rs, "last_measure_at"),
                rs.getObject("battery", Integer.class), rs.getString("last_error"), instant(rs, "created_at")
        );
    }

    private String write(Object value) {
        try {
            return json.writeValueAsString(value);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private <T> T read(String value, TypeReference<T> type) {
        try {
            return json.readValue(value, type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Unreadable sensor manager data", e);
        }
    }

    private static String cut(String error) {
        return error == null || error.length() <= MAX_ERROR ? error : error.substring(0, MAX_ERROR);
    }

    private static Timestamp ts(Instant instant) {
        return instant == null ? null : Timestamp.from(instant);
    }

    private static Instant instant(ResultSet rs, String column) throws SQLException {
        Timestamp value = rs.getTimestamp(column);
        return value == null ? null : value.toInstant();
    }
}
