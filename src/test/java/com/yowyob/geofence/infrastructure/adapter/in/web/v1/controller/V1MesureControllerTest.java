package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.support.MeasurementValueParser;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.IngestionResult;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.in.IngestMeasurementsUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.controller.GlobalExceptionHandler;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@WebFluxTest(V1MesureController.class)
@Import({GlobalExceptionHandler.class, MeasurementValueParser.class})
class V1MesureControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private IngestMeasurementsUseCase ingest_measurements_use_case;

    @MockitoBean
    private DevicePersistencePort device_persistence_port;

    @MockitoBean
    private ParameterPersistencePort parameter_persistence_port;

    @MockitoBean
    private PossibleValuePersistencePort possible_value_persistence_port;

    @Test
    void pingReturnsOkWhenApiKeyValid() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));

        webTestClient.get()
                .uri("/v1/mesures/{objetId}/ping?apiKey={apiKey}", object_id, device.api_key())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.ok").isEqualTo(true);
    }

    @Test
    void pingAcceptsHeaderApiKey() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));

        webTestClient.get()
                .uri("/v1/mesures/{objetId}/ping", object_id)
                .header("X-Api-Key", device.api_key())
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.ok").isEqualTo(true);
    }

    @Test
    void pingReturnsUnauthorizedWhenApiKeyMissing() {
        UUID object_id = UUID.randomUUID();

        webTestClient.get()
                .uri("/v1/mesures/{objetId}/ping", object_id)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Clé API requise.");
    }

    @Test
    void pingReturnsForbiddenWhenDeviceInactive() {
        UUID object_id = UUID.randomUUID();
        Device device = new Device(
                UUID.randomUUID(), object_id, "Mobile", "dev_inactive0000000000", false, Instant.now(), Instant.now()
        );

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));

        webTestClient.get()
                .uri("/v1/mesures/{objetId}/ping?apiKey={apiKey}", object_id, device.api_key())
                .exchange()
                .expectStatus().isForbidden()
                .expectBody()
                .jsonPath("$.message").isEqualTo("Appareil inactif.");
    }

    @Test
    void ingestAcceptsMeasurementWithApiKey() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");
        NumericParameter parameter = NumericParameter.create(object_id, "temperature", "0", BigDecimal.ONE);
        UUID parameter_id = parameter.id();

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));
        when(parameter_persistence_port.findById(parameter_id)).thenReturn(Optional.of(parameter));
        when(ingest_measurements_use_case.ingest(eq(object_id), any(), any())).thenReturn(
                new IngestionResult(object_id, List.of("temperature"), List.of("temperature"), List.of(), List.of(), List.of(), 0, Instant.now())
        );

        webTestClient.post()
                .uri("/v1/mesures/{objetId}?apiKey={apiKey}", object_id, device.api_key())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "parametreId": "%s",
                          "valeur": 24.5,
                          "timestamp": "2026-06-06T10:30:00.000Z"
                        }
                        """.formatted(parameter_id))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.accepte").isEqualTo(true)
                .jsonPath("$.alertesDeclenchees").isEqualTo(0);
    }

    @Test
    void ingestAcceptsOptionalMetadonnees() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");
        NumericParameter parameter = NumericParameter.create(object_id, "temperature", "0", BigDecimal.ONE);
        UUID parameter_id = parameter.id();

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));
        when(parameter_persistence_port.findById(parameter_id)).thenReturn(Optional.of(parameter));
        when(ingest_measurements_use_case.ingest(eq(object_id), any(), any())).thenReturn(
                new IngestionResult(object_id, List.of("temperature"), List.of("temperature"), List.of(), List.of(), List.of(), 0, Instant.now())
        );

        webTestClient.post()
                .uri("/v1/mesures/{objetId}?apiKey={apiKey}", object_id, device.api_key())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "parametreId": "%s",
                          "valeur": 24.5,
                          "metadonnees": { "plateforme": "android", "version": "1.0.0" }
                        }
                        """.formatted(parameter_id))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.accepte").isEqualTo(true);
    }

    @Test
    void ingestBatchAcceptsMultipleMeasurements() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");
        NumericParameter temperature = NumericParameter.create(object_id, "temperature", "0", BigDecimal.ONE);
        NumericParameter humidity = NumericParameter.create(object_id, "humidity", "0", BigDecimal.ONE);
        UUID temperature_id = temperature.id();
        UUID humidity_id = humidity.id();

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));
        when(parameter_persistence_port.findById(temperature_id)).thenReturn(Optional.of(temperature));
        when(parameter_persistence_port.findById(humidity_id)).thenReturn(Optional.of(humidity));
        when(ingest_measurements_use_case.ingest(eq(object_id), any(), any())).thenReturn(
                new IngestionResult(object_id, List.of("temperature"), List.of("temperature"), List.of(), List.of(), List.of(), 1, Instant.now())
        );

        webTestClient.post()
                .uri("/v1/mesures/{objetId}/lot?apiKey={apiKey}", object_id, device.api_key())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "mesures": [
                            {
                              "parametreId": "%s",
                              "valeur": 24.5
                            },
                            {
                              "parametreId": "%s",
                              "valeur": 60
                            }
                          ]
                        }
                        """.formatted(temperature_id, humidity_id))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.accepte").isEqualTo(2)
                .jsonPath("$.alertesDeclenchees").isEqualTo(2)
                .jsonPath("$.echecs").isArray()
                .jsonPath("$.echecs.length()").isEqualTo(0);
    }

    /**
     * P6 : a non-numeric value on a NUMERIC parameter must be rejected with 400 instead of
     * being silently ignored by the ingestion pipeline.
     */
    @Test
    void ingestRejectsTextValueOnNumericParameter() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");
        NumericParameter parameter = NumericParameter.create(object_id, "temperature", "0", BigDecimal.ONE);

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));
        when(parameter_persistence_port.findById(parameter.id())).thenReturn(Optional.of(parameter));

        webTestClient.post()
                .uri("/v1/mesures/{objetId}?apiKey={apiKey}", object_id, device.api_key())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "parametreId": "%s",
                          "valeur": "chaud"
                        }
                        """.formatted(parameter.id()))
                .exchange()
                .expectStatus().isBadRequest();
    }

    /**
     * P6 : a STRING value outside {@code valeursAutorisees} must be rejected with 400.
     */
    @Test
    void ingestRejectsStringValueOutsideAllowedValues() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");
        StringParameter parameter = StringParameter.create(object_id, "etat", "{}");

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));
        when(parameter_persistence_port.findById(parameter.id())).thenReturn(Optional.of(parameter));
        when(possible_value_persistence_port.findAllByStringParameterId(parameter.id()))
                .thenReturn(List.of(
                        PossibleValue.create(parameter.id(), "OUVERT", false),
                        PossibleValue.create(parameter.id(), "FERME", false)
                ));

        webTestClient.post()
                .uri("/v1/mesures/{objetId}?apiKey={apiKey}", object_id, device.api_key())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "parametreId": "%s",
                          "valeur": "INCONNU"
                        }
                        """.formatted(parameter.id()))
                .exchange()
                .expectStatus().isBadRequest();
    }

    /** Installed phones send "4G" and "DECHARGE", the web form declared "MOBILE_4G" and "SUR_BATTERIE". */
    @Test
    void ingestBatchUnderstandsPhoneStates() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");
        StringParameter network = StringParameter.create(object_id, "Type de connexion", "WIFI");
        StringParameter charge = StringParameter.create(object_id, "État de charge", "PLEINE");

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));
        when(parameter_persistence_port.findById(network.id())).thenReturn(Optional.of(network));
        when(parameter_persistence_port.findById(charge.id())).thenReturn(Optional.of(charge));
        when(possible_value_persistence_port.findAllByStringParameterId(network.id()))
                .thenReturn(allowed(network, "WIFI", "MOBILE_4G", "MOBILE_3G", "HORS_LIGNE"));
        when(possible_value_persistence_port.findAllByStringParameterId(charge.id()))
                .thenReturn(allowed(charge, "EN_CHARGE", "SUR_BATTERIE", "PLEINE", "FAIBLE"));
        when(ingest_measurements_use_case.ingest(eq(object_id), any(), any())).thenReturn(
                new IngestionResult(object_id, List.of(), List.of(), List.of(), List.of(), List.of(), 0, Instant.now())
        );

        webTestClient.post()
                .uri("/v1/mesures/{objetId}/lot?apiKey={apiKey}", object_id, device.api_key())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {"mesures": [{"parametreId": "%s", "valeur": "4G"}, {"parametreId": "%s", "valeur": "DECHARGE"}]}
                        """.formatted(network.id(), charge.id()))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.accepte").isEqualTo(2)
                .jsonPath("$.echecs.length()").isEqualTo(0);

        verify(ingest_measurements_use_case).ingest(eq(object_id), eq(Map.of("Type de connexion", "MOBILE_4G")), any());
        verify(ingest_measurements_use_case).ingest(eq(object_id), eq(Map.of("État de charge", "SUR_BATTERIE")), any());
    }

    private static List<PossibleValue> allowed(StringParameter parameter, String... values) {
        return Stream.of(values).map(value -> PossibleValue.create(parameter.id(), value, false)).toList();
    }

    @Test
    void ingestBatchReturnsPartialFailures() {
        UUID object_id = UUID.randomUUID();
        Device device = Device.create(object_id, "Mobile");
        NumericParameter temperature = NumericParameter.create(object_id, "temperature", "0", BigDecimal.ONE);
        UUID temperature_id = temperature.id();
        UUID unknown_id = UUID.randomUUID();

        when(device_persistence_port.findByApiKey(device.api_key())).thenReturn(Optional.of(device));
        when(parameter_persistence_port.findById(temperature_id)).thenReturn(Optional.of(temperature));
        when(parameter_persistence_port.findById(unknown_id)).thenReturn(Optional.empty());
        when(ingest_measurements_use_case.ingest(eq(object_id), any(), any())).thenReturn(
                new IngestionResult(object_id, List.of("temperature"), List.of("temperature"), List.of(), List.of(), List.of(), 0, Instant.now())
        );

        webTestClient.post()
                .uri("/v1/mesures/{objetId}/lot?apiKey={apiKey}", object_id, device.api_key())
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "mesures": [
                            {
                              "parametreId": "%s",
                              "valeur": 24.5
                            },
                            {
                              "parametreId": "%s",
                              "valeur": 60
                            }
                          ]
                        }
                        """.formatted(temperature_id, unknown_id))
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.accepte").isEqualTo(1)
                .jsonPath("$.echecs.length()").isEqualTo(1);
    }
}
