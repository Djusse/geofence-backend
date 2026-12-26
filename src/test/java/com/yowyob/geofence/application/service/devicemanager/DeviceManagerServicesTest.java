package com.yowyob.geofence.application.service.devicemanager;

import com.yowyob.geofence.domain.port.out.ParameterDetailsPersistencePort;
import com.yowyob.geofence.domain.exception.DeviceManagerException;
import com.yowyob.geofence.domain.exception.ParameterLimitExceededException;
import com.yowyob.geofence.domain.exception.VendorApiException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorAuth;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorSettings;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.DeviceModel;
import com.yowyob.geofence.domain.model.devicemanager.ManagedDevice;
import com.yowyob.geofence.domain.model.devicemanager.ModelMeasure;
import com.yowyob.geofence.domain.model.devicemanager.VendorResponse;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import com.yowyob.geofence.domain.port.in.ManageParameterUseCase;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.VendorApiPort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeviceManagerServicesTest {

    private static final String CODE = "YF-AAAA-BBBB-CCCC";
    private static final Instant T0 = Instant.parse("2026-12-26T09:00:00Z");

    private final DeviceManagerPersistencePort persistence = mock(DeviceManagerPersistencePort.class);
    private final ManageParameterUseCase parameters = mock(ManageParameterUseCase.class);
    private final ManageDeviceUseCase devices = mock(ManageDeviceUseCase.class);
    private final DevicePersistencePort device_persistence = mock(DevicePersistencePort.class);
    private final VendorApiPort vendor_api = mock(VendorApiPort.class);
    private final IngestMeasurementsUseCase ingestion = mock(IngestMeasurementsUseCase.class);
    private final PlatformObjectPersistencePort objects = mock(PlatformObjectPersistencePort.class);
    private final DeviceParameterProvisioner provisioner = new DeviceParameterProvisioner(
            parameters, persistence, mock(ParameterDetailsPersistencePort.class));
    private final DeviceActivationService activation =
            new DeviceActivationService(persistence, devices, device_persistence, provisioner);
    private final DeviceCollectService collect =
            new DeviceCollectService(persistence, vendor_api, provisioner, ingestion, objects);
    private final DeviceCatalogService catalog = new DeviceCatalogService(persistence, vendor_api);

    private final UUID platform_id = UUID.randomUUID();
    private final UUID object_id = UUID.randomUUID();
    private final DeviceConnector connector = connector("/d/{id}", null, 0);
    private final DeviceModel model = new DeviceModel(UUID.randomUUID(), connector.id(), "Sonde", null, List.of(
            measure("t", "Température", "°C", "temp"), measure("h", "Humidité", "%", "hum")), null, T0, T0);
    private final NumericParameter temperature = NumericParameter.create(object_id, "Température (°C)", "{}", BigDecimal.ONE);
    private final NumericParameter humidity = NumericParameter.create(object_id, "Humidité (%)", "{}", BigDecimal.ONE);

    private static ModelMeasure measure(String key, String name, String unit, String path) {
        return new ModelMeasure(key, name, ParameterType.NUMERIC, unit, path, null, null, null);
    }

    private static DeviceConnector connector(String data_path, String device_id_path, int failures) {
        return new DeviceConnector(UUID.randomUUID(), "Fabricant", DeviceConnector.Mode.PULL, "https://api.example.com",
                new ConnectorSettings(null, null, null, null, data_path, "items", device_id_path, "at", null),
                new ConnectorAuth(ConnectorAuth.Type.BEARER, null, "s3cret", null, null, null, null, null),
                60, true, "token", null, null, failures, T0, T0, T0);
    }

    private ManagedDevice sensor(UUID linked_object, Map<String, UUID> ids) {
        return new ManagedDevice(UUID.randomUUID(), model.id(), "S1", null, CODE, true, linked_object, ids,
                T0, null, linked_object == null ? null : T0, null, null, T0);
    }

    @BeforeEach
    void setUp() {
        when(persistence.findModel(model.id())).thenReturn(Optional.of(model));
        when(persistence.findConnector(connector.id())).thenReturn(Optional.of(connector));
        when(parameters.createNumericParameter(any(), any(), eq("Température (°C)"), any(), any())).thenReturn(temperature);
        when(parameters.createNumericParameter(any(), any(), eq("Humidité (%)"), any(), any())).thenReturn(humidity);
        PlatformObject object = mock(PlatformObject.class);
        when(object.platform_id()).thenReturn(platform_id);
        when(objects.findById(object_id)).thenReturn(Optional.of(object));
        when(device_persistence.save(any())).thenAnswer(call -> call.getArgument(0));
    }

    private void givenObjectDevice() {
        when(devices.listDevices(platform_id, object_id)).thenReturn(List.of(
                Device.create(object_id, "Dispositif", DeviceType.MOBILE_APP, 30)));
    }

    @Test
    void activationLinksTheSensorAndCreatesItsParameters() {
        ManagedDevice free = sensor(null, Map.of());
        givenObjectDevice();
        when(persistence.findDeviceByCode(CODE)).thenReturn(Optional.of(free));
        when(persistence.claimDevice(eq(free.id()), eq(object_id), any(), any())).thenReturn(true);
        when(persistence.findDevice(free.id())).thenReturn(Optional.of(free));

        var result = activation.activate(platform_id, object_id, " yf aaaa-bbbbcccc ");

        assertThat(result.created()).containsExactly("Température (°C)", "Humidité (%)");
        assertThat(result.skipped()).isEmpty();
        assertThat(result.device().type()).isEqualTo(DeviceType.HARDWARE_SENSOR);
        assertThat(result.device().name()).isEqualTo("Boîtier — " + CODE);
        assertThat(result.device().transmission_interval_seconds()).isEqualTo(60);
        verify(persistence).pollSoon(eq(connector.id()), any());
    }

    @Test
    void planLimitKeepsTheSensorAndReportsTheMissingMeasures() {
        ManagedDevice free = sensor(null, Map.of());
        givenObjectDevice();
        when(persistence.findDeviceByCode(CODE)).thenReturn(Optional.of(free));
        when(persistence.claimDevice(any(), any(), any(), any())).thenReturn(true);
        when(persistence.findDevice(free.id())).thenReturn(Optional.of(free));
        when(parameters.createNumericParameter(any(), any(), eq("Humidité (%)"), any(), any()))
                .thenThrow(new ParameterLimitExceededException("limit"));

        var result = activation.activate(platform_id, object_id, CODE);

        assertThat(result.created()).containsExactly("Température (°C)");
        assertThat(result.skipped()).containsExactly("Humidité (%)");
    }

    @Test
    void codeIsRefusedWhenUnknownOrUsedElsewhere() {
        assertThatThrownBy(() -> activation.activate(platform_id, object_id, "YF-XXXX-XXXX-XXXX"))
                .isInstanceOf(DeviceManagerException.class).hasMessageContaining("inconnu");
        when(persistence.findDeviceByCode(CODE)).thenReturn(Optional.of(sensor(UUID.randomUUID(), Map.of())));
        assertThatThrownBy(() -> activation.activate(platform_id, object_id, CODE))
                .isInstanceOf(DeviceManagerException.class).hasMessageContaining("déjà associé");
        verify(persistence, never()).claimDevice(any(), any(), any(), any());
    }

    @Test
    void failedActivationPutsTheSensorBackInStock() {
        ManagedDevice free = sensor(null, Map.of());
        givenObjectDevice();
        when(persistence.findDeviceByCode(CODE)).thenReturn(Optional.of(free));
        when(persistence.claimDevice(any(), any(), any(), any())).thenReturn(true);
        when(persistence.findDevice(free.id())).thenReturn(Optional.of(free));
        when(parameters.createNumericParameter(any(), any(), any(), any(), any())).thenThrow(new IllegalStateException("db"));

        assertThatThrownBy(() -> activation.activate(platform_id, object_id, CODE)).hasMessage("db");
        verify(persistence).releaseDevice(eq(free.id()), any());
    }

    @Test
    void generatedCodesAreReadableAndSurviveTyping() {
        String code = DeviceActivationService.newCode();
        assertThat(code).matches("YF(-[2-9A-HJKMNP-Z]{4}){3}");
        assertThat(DeviceActivationService.normalize(code.toLowerCase().replace("-", " "))).isEqualTo(code);
    }

    @Test
    void onlyNewReadingsAreIngestedUnderTheCurrentParameterName() {
        ManagedDevice linked = sensor(object_id, Map.of("t", temperature.id(), "h", UUID.randomUUID()));
        when(persistence.findLinkedDevices(connector.id())).thenReturn(List.of(linked));
        when(parameters.listParameters(platform_id, object_id, null)).thenReturn(List.of(temperature));
        when(vendor_api.get(connector, "/d/{id}", "S1", T0)).thenReturn(new VendorResponse(200, Map.of("items", List.of(
                Map.of("at", T0.toString(), "temp", 1, "hum", 1),
                Map.of("at", T0.plusSeconds(120).toString(), "temp", 3, "hum", 3),
                Map.of("at", T0.plusSeconds(60).toString(), "temp", 2, "hum", 2))), 1));

        assertThat(collect.collect(connector.id())).isEqualTo(2);

        @SuppressWarnings("unchecked")
        ArgumentCaptor<Map<String, Object>> values = ArgumentCaptor.forClass(Map.class);
        verify(ingestion, times(2)).ingest(eq(object_id), values.capture(), any());
        // Humidity was deleted by the customer: neither fed nor recreated.
        assertThat(values.getAllValues()).allSatisfy(v -> assertThat(v).containsOnlyKeys("Température (°C)"));
        verify(parameters, never()).createNumericParameter(any(), any(), any(), any(), any());
        verify(persistence).recordContact(eq(linked.id()), eq(object_id), any(), eq(T0.plusSeconds(120)), any());
        verify(persistence).recordSync(eq(connector.id()), any(), eq(null), eq(0), any());
    }

    @Test
    void unknownSensorDoesNotStopTheOthersButRefusedCredentialsDo() {
        ManagedDevice lost = sensor(object_id, Map.of());
        when(persistence.findLinkedDevices(connector.id())).thenReturn(List.of(lost, lost));
        when(vendor_api.get(any(), any(), any(), any()))
                .thenThrow(new VendorApiException(VendorApiException.Kind.NOT_FOUND, "404"));
        collect.collect(connector.id());
        verify(persistence, times(2)).recordDeviceError(lost.id(), object_id, "404");
        verify(persistence).recordSync(eq(connector.id()), any(), eq(null), eq(0), any());

        org.mockito.Mockito.reset(vendor_api);
        when(vendor_api.get(any(), any(), any(), any()))
                .thenThrow(new VendorApiException(VendorApiException.Kind.AUTH, "401"));
        collect.collect(connector.id());
        verify(vendor_api, times(1)).get(any(), any(), any(), any());
        verify(persistence).recordSync(eq(connector.id()), eq(null), eq("401"), eq(1), any());
    }

    @Test
    void oneCallServesEverySensorWhenTheApiReturnsThemTogether() {
        DeviceConnector shared = connector("/all", "id", 3);
        DeviceModel shared_model = new DeviceModel(model.id(), shared.id(), "Sonde", null, model.measures(), null, T0, T0);
        when(persistence.findConnector(shared.id())).thenReturn(Optional.of(shared));
        when(persistence.findModel(model.id())).thenReturn(Optional.of(shared_model));
        ManagedDevice linked = sensor(object_id, Map.of("t", temperature.id(), "h", humidity.id()));
        when(persistence.findLinkedDevices(shared.id())).thenReturn(List.of(linked, linked));
        when(parameters.listParameters(platform_id, object_id, null)).thenReturn(List.of(temperature, humidity));
        when(vendor_api.get(shared, "/all", null, null)).thenReturn(new VendorResponse(200, Map.of("items", List.of(
                Map.of("id", "S1", "at", T0.plusSeconds(60).toString(), "temp", 2),
                Map.of("id", "S2", "at", T0.plusSeconds(60).toString(), "temp", 99))), 1));

        collect.collect(shared.id());

        verify(vendor_api, times(1)).get(any(), any(), any(), any());
        verify(ingestion, times(2)).ingest(eq(object_id), eq(Map.of("Température (°C)", new BigDecimal("2"))), any());
    }

    @Test
    void storedSecretIsNotSentToAnotherHost() {
        var draft = new DeviceCatalogService.ConnectorDraft("Fabricant", DeviceConnector.Mode.PULL, "https://evil.example.org",
                connector.settings(), connector.auth().withSecret(null), 60, true);
        assertThatThrownBy(() -> catalog.updateConnector(connector.id(), draft)).hasMessageContaining("ressaisissez");
        assertThatThrownBy(() -> catalog.testData(draft, connector.id(), "S1", null, null, null))
                .hasMessageContaining("ressaisissez");
        verify(vendor_api, never()).get(any(), any(), any(), any());

        var same_host = new DeviceCatalogService.ConnectorDraft("Nouveau nom", DeviceConnector.Mode.PULL,
                "https://api.example.com/v2", connector.settings(), connector.auth().withSecret(null), 60, true);
        catalog.updateConnector(connector.id(), same_host);
        ArgumentCaptor<DeviceConnector> saved = ArgumentCaptor.forClass(DeviceConnector.class);
        verify(persistence).updateConnector(saved.capture());
        assertThat(saved.getValue().auth().secret()).isEqualTo("s3cret");
    }

    @Test
    void sampleTestShowsWhatEachMeasureWouldRead() {
        var draft = new DeviceCatalogService.ConnectorDraft("x", DeviceConnector.Mode.PUSH, null,
                new ConnectorSettings(null, null, null, null, null, "data", "id", "at", null), null, null, true);
        var report = catalog.testData(draft, null, null,
                "{\"data\":[{\"id\":\"S1\",\"at\":1798275600,\"temp\":4.2}]}", model.measures(), null);
        assertThat(report.ok()).isTrue();
        assertThat(report.measures()).containsEntry("t", new BigDecimal("4.2")).containsEntry("h", null);
        assertThat(report.fields()).containsKeys("id", "at", "temp");
        assertThat(report.measuredAt()).isEqualTo(T0);
        verify(vendor_api, never()).get(any(), any(), any(), any());
    }
}
