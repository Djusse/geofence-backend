package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.port.in.ManageDeviceUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@WebFluxTest(DeviceController.class)
@Import(GlobalExceptionHandler.class)
class DeviceControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private ManageDeviceUseCase manageDeviceUseCase;

    @Test
    void shouldRegisterDeviceSuccessfully() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        Device device = new Device(
                UUID.randomUUID(), object_id, "GPS", "dev_testkey1234567890",
                DeviceType.MOBILE_APP, 60, true, Instant.now(), Instant.now()
        );

        when(manageDeviceUseCase.registerDevice(
                eq(platform_id), eq(object_id), eq("GPS"), eq(DeviceType.MOBILE_APP), eq(60)))
                .thenReturn(device);

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects/{objectId}/devices", platform_id, object_id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"GPS\",\"transmissionIntervalSeconds\":60}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.name").isEqualTo("GPS")
                .jsonPath("$.typeAppareil").isEqualTo("mobile_app")
                .jsonPath("$.transmissionIntervalSeconds").isEqualTo(60)
                .jsonPath("$.supportsQrCode").isEqualTo(true);
    }

    @Test
    void shouldRegisterHardwareSensorDevice() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        Device device = new Device(
                UUID.randomUUID(), object_id, "Sonde", "dev_testkey1234567890",
                DeviceType.HARDWARE_SENSOR, 300, true, Instant.now(), Instant.now()
        );

        when(manageDeviceUseCase.registerDevice(
                eq(platform_id), eq(object_id), eq("Sonde"), eq(DeviceType.HARDWARE_SENSOR), eq(300)))
                .thenReturn(device);

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects/{objectId}/devices", platform_id, object_id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"Sonde\",\"typeAppareil\":\"hardware_sensor\","
                        + "\"transmissionIntervalSeconds\":300}")
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.typeAppareil").isEqualTo("hardware_sensor")
                .jsonPath("$.transmissionIntervalSeconds").isEqualTo(300)
                .jsonPath("$.supportsQrCode").isEqualTo(false);
    }

    @Test
    void shouldRejectDeviceWithoutTransmissionInterval() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();

        webTestClient.post()
                .uri("/api/platforms/{platformId}/objects/{objectId}/devices", platform_id, object_id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"GPS\"}")
                .exchange()
                .expectStatus().isBadRequest();
    }

    @Test
    void shouldReturnNotFoundWhenDeviceMissing() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        UUID device_id = UUID.randomUUID();
        when(manageDeviceUseCase.getDevice(platform_id, object_id, device_id)).thenReturn(Optional.empty());

        webTestClient.get()
                .uri("/api/platforms/{platformId}/objects/{objectId}/devices/{deviceId}",
                        platform_id, object_id, device_id)
                .exchange()
                .expectStatus().isNotFound();
    }

    @Test
    void shouldReturnNotFoundWhenDeviceNotFoundOnUpdate() {
        UUID platform_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        UUID device_id = UUID.randomUUID();
        when(manageDeviceUseCase.updateDevice(eq(platform_id), eq(object_id), eq(device_id), eq("New")))
                .thenThrow(new DeviceNotFoundException("Device not found"));

        webTestClient.put()
                .uri("/api/platforms/{platformId}/objects/{objectId}/devices/{deviceId}",
                        platform_id, object_id, device_id)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("{\"name\":\"New\"}")
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("DEVICE_NOT_FOUND");
    }
}
