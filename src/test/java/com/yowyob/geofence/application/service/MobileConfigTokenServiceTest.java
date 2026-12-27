package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ParameterDetails;
import com.yowyob.geofence.config.IngestionProperties;
import com.yowyob.geofence.config.MobileConfigProperties;
import com.yowyob.geofence.domain.exception.DeviceNotFoundException;
import com.yowyob.geofence.domain.exception.MobileConfigTokenExpiredException;
import com.yowyob.geofence.domain.exception.MobileConfigTokenNotFoundException;
import com.yowyob.geofence.domain.exception.MobileConfigUnavailableException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.DeviceType;
import com.yowyob.geofence.domain.model.MobileConfigToken;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PossibleValue;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.port.in.MobileConfigPayload;
import com.yowyob.geofence.domain.port.in.MobileConfigTokenIssued;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.MobileConfigTokenPersistencePort;
import com.yowyob.geofence.domain.port.out.NumericRulePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterDetailsPersistencePort;
import com.yowyob.geofence.domain.port.out.PossibleValuePersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Unit tests for the L8 mobile pairing token flow.
 *
 * <p>The two regressions this suite guards against are exactly the ones that
 * motivated the token design: a payload that lost its parameter mappings and a
 * payload that lost the device-imposed transmission interval.</p>
 */
class MobileConfigTokenServiceTest {

    private static final int DEVICE_INTERVAL_SECONDS = 120;
    private static final String DEVICE_API_KEY = "dev_secret_key";

    private MobileConfigTokenPersistencePort token_persistence;
    private PlatformObjectPersistencePort object_persistence;
    private DevicePersistencePort device_persistence;
    private ParameterPersistencePort parameter_persistence;
    private PossibleValuePersistencePort possible_value_persistence;
    private ParameterDetailsPersistencePort parameter_details;
    private NumericRulePersistencePort numeric_rules;
    private IngestionProperties ingestion_properties;
    private MobileConfigTokenService service;

    private UUID platform_id;
    private UUID object_id;
    private UUID device_id;
    private PlatformObject object;
    private Device mobile_device;

    @BeforeEach
    void setUp() {
        token_persistence = mock(MobileConfigTokenPersistencePort.class);
        object_persistence = mock(PlatformObjectPersistencePort.class);
        device_persistence = mock(DevicePersistencePort.class);
        parameter_persistence = mock(ParameterPersistencePort.class);
        possible_value_persistence = mock(PossibleValuePersistencePort.class);
        parameter_details = mock(ParameterDetailsPersistencePort.class);

        numeric_rules = mock(NumericRulePersistencePort.class);

        ingestion_properties = new IngestionProperties();
        ingestion_properties.setBaseUrl("https://api.test/v1/mesures");

        service = newService(5);

        platform_id = UUID.randomUUID();
        object_id = UUID.randomUUID();
        device_id = UUID.randomUUID();
        object = new PlatformObject(
                object_id, platform_id, "Camion 1", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        mobile_device = device(device_id, DeviceType.MOBILE_APP, true);

        when(token_persistence.save(any(MobileConfigToken.class))).thenAnswer(inv -> inv.getArgument(0));
        when(parameter_persistence.findAllByObjectId(object_id)).thenReturn(List.of());
        when(token_persistence.findAllByDeviceId(any())).thenReturn(List.of());
    }

    // ------------------------------------------------------------------
    // L8.3 — minting
    // ------------------------------------------------------------------

    @Test
    void shouldMintATokenWhoseUrlResolvesToTheRawSecret() {
        stubMintableDevice();

        MobileConfigTokenIssued issued = service.issueToken(
                platform_id, object_id, device_id, null, UUID.randomUUID()
        );

        assertThat(issued.rawToken()).isNotBlank();
        assertThat(issued.configUrl()).isEqualTo("https://api.test/v1/config-mobile/" + issued.rawToken());
        assertThat(issued.objectId()).isEqualTo(object_id);
        assertThat(issued.deviceId()).isEqualTo(device_id);
        assertThat(issued.expiresAt()).isAfter(issued.createdAt());
    }

    @Test
    void shouldPersistOnlyTheHashOfTheRawToken() {
        stubMintableDevice();

        MobileConfigTokenIssued issued = service.issueToken(
                platform_id, object_id, device_id, null, UUID.randomUUID()
        );

        ArgumentCaptor<MobileConfigToken> saved = ArgumentCaptor.forClass(MobileConfigToken.class);
        verify(token_persistence).save(saved.capture());

        String expected_hash = MobileConfigTokenService.hashToken(issued.rawToken());
        assertThat(expected_hash).hasSize(64);
        assertThat(saved.getValue().token_hash()).isEqualTo(expected_hash);
        // The secret itself must never reach the database.
        assertThat(saved.getValue().token_hash()).isNotEqualTo(issued.rawToken());
    }

    @Test
    void shouldUseTheConfiguredDefaultValidityWhenNoneIsRequested() {
        stubMintableDevice();

        MobileConfigTokenIssued issued = service.issueToken(
                platform_id, object_id, device_id, null, UUID.randomUUID()
        );

        assertThat(Duration.between(issued.createdAt(), issued.expiresAt()))
                .isBetween(Duration.ofDays(29), Duration.ofDays(31));
    }

    @Test
    void shouldClampAnImpossiblyShortValidity() {
        stubMintableDevice();

        MobileConfigTokenIssued issued = service.issueToken(
                platform_id, object_id, device_id, Duration.ofSeconds(1), UUID.randomUUID()
        );

        assertThat(Duration.between(issued.createdAt(), issued.expiresAt()))
                .isBetween(
                        MobileConfigToken.MIN_VALIDITY.minusSeconds(1),
                        MobileConfigToken.MIN_VALIDITY.plusSeconds(1)
                );
    }

    @Test
    void shouldClampAnAbsurdlyLongValidity() {
        stubMintableDevice();

        MobileConfigTokenIssued issued = service.issueToken(
                platform_id, object_id, device_id, Duration.ofDays(5_000), UUID.randomUUID()
        );

        assertThat(Duration.between(issued.createdAt(), issued.expiresAt()))
                .isBetween(
                        MobileConfigToken.MAX_VALIDITY.minusSeconds(1),
                        MobileConfigToken.MAX_VALIDITY.plusSeconds(1)
                );
    }

    @Test
    void shouldRefuseToMintForAHardwareSensor() {
        Device hardware = device(device_id, DeviceType.HARDWARE_SENSOR, true);
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(hardware));

        assertThatThrownBy(() -> service.issueToken(platform_id, object_id, device_id, null, null))
                .isInstanceOf(MobileConfigUnavailableException.class)
                .hasMessageContaining("hardware_sensor");

        verify(token_persistence, never()).save(any(MobileConfigToken.class));
    }

    @Test
    void shouldRejectMintingOnAnObjectOfAnotherPlatform() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));

        assertThatThrownBy(() -> service.issueToken(UUID.randomUUID(), object_id, device_id, null, null))
                .isInstanceOf(PlatformObjectNotFoundException.class);
    }

    @Test
    void shouldRejectMintingForADeviceCarriedByAnotherObject() {
        Device elsewhere = new Device(
                device_id, UUID.randomUUID(), "Dispositif", DEVICE_API_KEY, DeviceType.MOBILE_APP,
                DEVICE_INTERVAL_SECONDS, true, Instant.now(), Instant.now()
        );
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(elsewhere));

        assertThatThrownBy(() -> service.issueToken(platform_id, object_id, device_id, null, null))
                .isInstanceOf(DeviceNotFoundException.class);
    }

    @Test
    void shouldRevokeTheOldestTokenWhenTheDeviceCeilingIsReached() {
        service = newService(2);
        stubMintableDevice();

        MobileConfigToken oldest = token(Instant.now().minusSeconds(2_000));
        MobileConfigToken newest = token(Instant.now().minusSeconds(1_000));
        // Deliberately unsorted: the service is the one that orders by creation.
        when(token_persistence.findAllByDeviceId(device_id)).thenReturn(List.of(newest, oldest));

        service.issueToken(platform_id, object_id, device_id, null, UUID.randomUUID());

        assertThat(oldest.isRevoked()).isTrue();
        assertThat(newest.isRevoked()).isFalse();
    }

    // ------------------------------------------------------------------
    // L8.2 — public resolution
    // ------------------------------------------------------------------

    @Test
    void shouldResolveTheCompletePayloadIncludingIntervalAndMappings() {
        stubResolvableDevice();

        StringParameter mode = StringParameter.create(object_id, "mode", "nuit");
        NumericParameter vitesse = NumericParameter.create(
                object_id, "vitesse", "0", new BigDecimal("0.1")
        );
        when(parameter_persistence.findAllByObjectId(object_id)).thenReturn(List.of(vitesse, mode));
        when(possible_value_persistence.findAllByStringParameterId(mode.id())).thenReturn(List.of(
                PossibleValue.create(mode.id(), "jour", false),
                PossibleValue.create(mode.id(), "nuit", true)
        ));
        stubResolvableToken();

        MobileConfigPayload payload = service.resolvePayload("raw-secret");

        assertThat(payload.objectId()).isEqualTo(object_id);
        assertThat(payload.deviceId()).isEqualTo(device_id);
        assertThat(payload.deviceKind()).isEqualTo(MobileQrConfigBuilder.DEVICE_KIND_MOBILE_APP);
        assertThat(payload.objectName()).isEqualTo("Camion 1");

        Map<String, Object> configuration = payload.configuration();
        assertThat(configuration.get("schema")).isEqualTo(MobileQrConfigBuilder.SCHEMA);
        assertThat(configuration.get("v")).isEqualTo(MobileQrConfigBuilder.VERSION);
        // The interval is the regression this whole flow exists to prevent.
        assertThat(configuration.get("transmissionIntervalSeconds")).isEqualTo(DEVICE_INTERVAL_SECONDS);
        assertThat(configuration.get("lienEnvoi"))
                .isEqualTo(ingestion_properties.buildDeviceIngestionUrl(object_id, DEVICE_API_KEY));

        // "vitesse" matches a catalogue alias, "mode" becomes a fictif sensor.
        assertThat(rendered(configuration)).contains("gps_vitesse");
        assertThat(rendered(configuration)).contains(mode.id().toString());
        assertThat(rendered(configuration)).contains("jour");
        assertThat(rendered(configuration)).contains("nuit");
    }

    @Test
    void shouldKeepTheChosenPhoneSensorWhenTheParameterIsRenamed() {
        stubResolvableDevice();
        NumericParameter renamed = NumericParameter.create(object_id, "Vitesse du camion", "0", new BigDecimal("0.1"));
        when(parameter_persistence.findAllByObjectId(object_id)).thenReturn(List.of(renamed));
        when(parameter_details.findAll(List.of(renamed.id())))
                .thenReturn(Map.of(renamed.id(), new ParameterDetails("km/h", "gps_vitesse")));
        stubResolvableToken();

        Map<String, Object> configuration = service.resolvePayload("raw-secret").configuration();

        assertThat((List<?>) configuration.get("capteursFictifs")).isEmpty();
        assertThat(rendered(configuration)).contains("gps_vitesse").contains("km/h");
    }

    @Test
    void shouldRecordUsageOnEverySuccessfullResolution() {
        stubResolvableDevice();
        MobileConfigToken stored = stubResolvableToken();

        service.resolvePayload("raw-secret");

        assertThat(stored.use_count()).isEqualTo(1L);
        assertThat(stored.last_used_at()).isNotNull();
        verify(token_persistence).save(stored);
    }

    @Test
    void shouldRejectAnUnknownToken() {
        when(token_persistence.findByHash(any())).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.resolvePayload("nope"))
                .isInstanceOf(MobileConfigTokenNotFoundException.class)
                .hasMessageContaining("introuvable");
    }

    @Test
    void shouldRejectABlankTokenWithoutTouchingPersistence() {
        assertThatThrownBy(() -> service.resolvePayload("   "))
                .isInstanceOf(MobileConfigTokenNotFoundException.class);

        verify(token_persistence, never()).findByHash(any());
    }

    @Test
    void shouldRejectAnExpiredToken() {
        stubResolvableDevice();
        MobileConfigToken expired = new MobileConfigToken(
                UUID.randomUUID(), object_id, device_id,
                MobileConfigTokenService.hashToken("raw-secret"),
                Instant.now().minusSeconds(60), null, null, 0L, null,
                Instant.now().minusSeconds(86_400)
        );
        when(token_persistence.findByHash(any())).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.resolvePayload("raw-secret"))
                .isInstanceOf(MobileConfigTokenExpiredException.class)
                .hasMessageContaining("expiré");
    }

    @Test
    void shouldRejectARevokedToken() {
        stubResolvableDevice();
        MobileConfigToken revoked = new MobileConfigToken(
                UUID.randomUUID(), object_id, device_id,
                MobileConfigTokenService.hashToken("raw-secret"),
                Instant.now().plusSeconds(3_600), Instant.now().minusSeconds(30), null, 0L, null,
                Instant.now().minusSeconds(86_400)
        );
        when(token_persistence.findByHash(any())).thenReturn(Optional.of(revoked));

        assertThatThrownBy(() -> service.resolvePayload("raw-secret"))
                .isInstanceOf(MobileConfigTokenExpiredException.class)
                .hasMessageContaining("révoqué");
    }

    @Test
    void shouldRejectResolutionWhenTheDeviceIsDeactivated() {
        Device inactive = device(device_id, DeviceType.MOBILE_APP, false);
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(inactive));
        stubResolvableToken();

        assertThatThrownBy(() -> service.resolvePayload("raw-secret"))
                .isInstanceOf(MobileConfigUnavailableException.class)
                .hasMessageContaining("désactivé");
    }

    @Test
    void shouldRejectResolutionWhenTheObjectIsDeactivated() {
        object.deactivate();
        stubResolvableDevice();
        stubResolvableToken();

        assertThatThrownBy(() -> service.resolvePayload("raw-secret"))
                .isInstanceOf(MobileConfigUnavailableException.class)
                .hasMessageContaining("objet");
    }

    @Test
    void shouldRejectResolutionWhenTheDeviceBecameAHardwareSensor() {
        Device hardware = device(device_id, DeviceType.HARDWARE_SENSOR, true);
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(hardware));
        stubResolvableToken();

        assertThatThrownBy(() -> service.resolvePayload("raw-secret"))
                .isInstanceOf(MobileConfigUnavailableException.class)
                .hasMessageContaining("hardware_sensor");
    }

    @Test
    void shouldNotLeakExistenceOfADeletedDevice() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.empty());
        stubResolvableToken();

        assertThatThrownBy(() -> service.resolvePayload("raw-secret"))
                .isInstanceOf(MobileConfigTokenNotFoundException.class);
    }

    // ------------------------------------------------------------------
    // Revocation entry point
    // ------------------------------------------------------------------

    @Test
    void shouldDelegateRevocationToPersistence() {
        service.revokeAllForDevice(device_id);

        verify(token_persistence).revokeAllByDeviceId(device_id);
    }

    @Test
    void shouldIgnoreRevocationForANullDevice() {
        service.revokeAllForDevice(null);

        verify(token_persistence, never()).revokeAllByDeviceId(any());
    }

    // ------------------------------------------------------------------
    // Fixtures
    // ------------------------------------------------------------------

    private MobileConfigTokenService newService(int max_active_tokens) {
        MobileConfigProperties properties = new MobileConfigProperties();
        properties.setPublicBaseUrl("https://api.test");
        properties.setPath("/v1/config-mobile");
        properties.setDefaultValidityDays(30);
        properties.setMaxActiveTokensPerDevice(max_active_tokens);

        return new MobileConfigTokenService(
                token_persistence,
                object_persistence,
                device_persistence,
                parameter_persistence,
                possible_value_persistence,
                parameter_details,
                numeric_rules,
                ingestion_properties,
                properties
        );
    }

    private Device device(UUID id, DeviceType type, boolean active) {
        Instant now = Instant.now();
        return new Device(
                id, object_id, "Dispositif", DEVICE_API_KEY, type,
                DEVICE_INTERVAL_SECONDS, active, now, now
        );
    }

    private MobileConfigToken token(Instant created_at) {
        return new MobileConfigToken(
                UUID.randomUUID(), object_id, device_id,
                MobileConfigTokenService.hashToken("raw-secret"),
                created_at.plus(MobileConfigToken.DEFAULT_VALIDITY), null, null, 0L, null, created_at
        );
    }

    /** The same object/device lookup serves minting and resolution. */
    private void stubMintableDevice() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));
        when(device_persistence.findById(device_id)).thenReturn(Optional.of(mobile_device));
    }

    private void stubResolvableDevice() {
        stubMintableDevice();
    }

    private MobileConfigToken stubResolvableToken() {
        MobileConfigToken stored = token(Instant.now());
        when(token_persistence.findByHash(any())).thenReturn(Optional.of(stored));
        return stored;
    }

    private static String rendered(Map<String, Object> configuration) {
        return configuration.toString();
    }
}
