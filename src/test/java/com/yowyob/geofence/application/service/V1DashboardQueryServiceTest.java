package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.Device;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.AppareilInactifV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.InscriptionRecenteV1;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class V1DashboardQueryServiceTest {

    private PlatformPersistencePort platform_persistence_port;
    private PlatformObjectPersistencePort object_persistence_port;
    private DevicePersistencePort device_persistence_port;
    private ParameterPersistencePort parameter_persistence_port;
    private ParameterMeasurementPersistencePort measurement_persistence_port;
    private UserPersistencePort user_persistence_port;
    private GetActiveSubscriptionUseCase get_active_subscription_use_case;
    private V1DashboardQueryService v1_dashboard_query_service;

    @BeforeEach
    void setUp() {
        platform_persistence_port = mock(PlatformPersistencePort.class);
        object_persistence_port = mock(PlatformObjectPersistencePort.class);
        device_persistence_port = mock(DevicePersistencePort.class);
        parameter_persistence_port = mock(ParameterPersistencePort.class);
        measurement_persistence_port = mock(ParameterMeasurementPersistencePort.class);
        user_persistence_port = mock(UserPersistencePort.class);
        get_active_subscription_use_case = mock(GetActiveSubscriptionUseCase.class);
        v1_dashboard_query_service = new V1DashboardQueryService(
                platform_persistence_port,
                object_persistence_port,
                device_persistence_port,
                parameter_persistence_port,
                measurement_persistence_port,
                user_persistence_port,
                get_active_subscription_use_case
        );
    }

    @Test
    void listInactiveDevices_returnsOnlyInactiveDevicesSortedByInactifDepuis() {
        UUID platform_id = UUID.randomUUID();
        UUID developer_id = UUID.randomUUID();
        UUID object_id = UUID.randomUUID();
        UUID parameter_id = UUID.randomUUID();
        Instant older = Instant.parse("2026-06-01T10:00:00Z");
        Instant newer = Instant.parse("2026-06-04T10:00:00Z");
        Instant measurement_at = Instant.parse("2026-06-03T08:00:00Z");

        Platform platform = new Platform(
                platform_id, developer_id, "Acme", null, true, Instant.now(), Instant.now(), null
        );
        PlatformObject object = new PlatformObject(
                object_id, platform_id, "Serre", developer_id, true, Instant.now(), Instant.now()
        );
        Device inactive_old = new Device(
                UUID.randomUUID(), object_id, "Sonde A", "dev_key_a", false, older, older
        );
        Device inactive_new = new Device(
                UUID.randomUUID(), object_id, "Sonde B", "dev_key_b", false, newer, newer
        );
        Device active = new Device(
                UUID.randomUUID(), object_id, "Sonde C", "dev_key_c", true, newer, newer
        );
        NumericParameter parameter = new NumericParameter(
                parameter_id,
                object_id,
                "temp",
                "{\"value\":20}",
                BigDecimal.ONE,
                Instant.now(),
                Instant.now()
        );

        when(platform_persistence_port.findById(platform_id)).thenReturn(Optional.of(platform));
        when(object_persistence_port.findAllByPlatformId(platform_id)).thenReturn(List.of(object));
        when(device_persistence_port.findAllByObjectId(object_id))
                .thenReturn(List.of(inactive_old, inactive_new, active));
        when(parameter_persistence_port.findAllByObjectId(object_id)).thenReturn(List.of(parameter));
        when(measurement_persistence_port.findLatestByParameterId(parameter_id))
                .thenReturn(Optional.of(ParameterMeasurement.numeric(
                        parameter_id,
                        BigDecimal.valueOf(21),
                        "{\"value\":21}",
                        measurement_at
                )));

        List<AppareilInactifV1> result = v1_dashboard_query_service.listInactiveDevices(platform_id, 10);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).nom()).isEqualTo("Sonde B");
        assertThat(result.get(1).nom()).isEqualTo("Sonde A");
        assertThat(result.get(0).derniereMesureAt()).isEqualTo(measurement_at);
        assertThat(result.get(0).utilisateurId()).isEqualTo(developer_id);
    }

    @Test
    void listRecentRegistrations_mergesPlatformsAndIndividualsSortedByDate() {
        Instant platform_date = Instant.parse("2026-06-05T12:00:00Z");
        Instant individual_date = Instant.parse("2026-06-06T08:00:00Z");
        UUID developer_id = UUID.randomUUID();
        UUID platform_id = UUID.randomUUID();
        UUID individual_id = UUID.randomUUID();

        Platform platform = new Platform(
                platform_id, developer_id, "AgriNova", null, true, platform_date, platform_date, null
        );
        UserAccount developer = UserAccount.restoreAccount(
                developer_id,
                "Paul",
                "Martin",
                "it@agrinova.io",
                "paul",
                "hash",
                UserRole.DEVELOPER,
                true,
                false,
                platform_date,
                platform_date
        );
        UserAccount individual = UserAccount.restoreAccount(
                individual_id,
                "Sophie",
                "Laurent",
                "sophie@email.fr",
                "sophie",
                "hash",
                UserRole.INDIVIDUAL,
                true,
                false,
                individual_date,
                individual_date
        );

        // L'« Espace personnel » technique du particulier ne doit pas apparaître une seconde fois
        Platform personal = new Platform(
                UUID.randomUUID(), individual_id, "Espace personnel", null, true, individual_date, individual_date, null
        );
        when(platform_persistence_port.findAll()).thenReturn(List.of(personal, platform));
        when(user_persistence_port.findById(individual_id)).thenReturn(Optional.of(individual));
        when(user_persistence_port.findById(developer_id)).thenReturn(Optional.of(developer));
        when(user_persistence_port.findRecentByRole(UserRole.INDIVIDUAL, 20))
                .thenReturn(List.of(individual));
        when(get_active_subscription_use_case.getActiveSubscription(developer_id))
                .thenReturn(Optional.of(activeSubscription("Pro")));
        when(get_active_subscription_use_case.getActiveSubscription(individual_id))
                .thenReturn(Optional.empty());

        List<InscriptionRecenteV1> result = v1_dashboard_query_service.listRecentRegistrations(20);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).type()).isEqualTo("particulier");
        assertThat(result.get(0).nom()).isEqualTo("Sophie Laurent");
        assertThat(result.get(0).plan()).isEqualTo("Gratuit");
        assertThat(result.get(1).type()).isEqualTo("plateforme");
        assertThat(result.get(1).nom()).isEqualTo("AgriNova");
        assertThat(result.get(1).plan()).isEqualTo("Pro");
        assertThat(result.get(1).statut()).isEqualTo("actif");
    }

    private static Subscription activeSubscription(String name) {
        Instant now = Instant.now();
        return new IndividualSubscription(
                UUID.randomUUID(),
                UUID.randomUUID(),
                name,
                BigDecimal.TEN,
                true,
                now.plusSeconds(86400),
                now,
                now,
                10,
                null
        );
    }
}
