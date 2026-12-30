package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertSummary;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RepartitionPlanV1;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class V1PlatformStatsServiceTest {

    private PlatformPersistencePort platform_persistence_port;
    private PlatformObjectPersistencePort object_persistence_port;
    private DevicePersistencePort device_persistence_port;
    private UserPersistencePort user_persistence_port;
    private ManageAlertsUseCase manage_alerts_use_case;
    private ParameterMeasurementPersistencePort measurement_persistence_port;
    private SubscriptionPersistencePort subscription_persistence_port;
    private V1PlatformStatsService v1_platform_stats_service;

    @BeforeEach
    void setUp() {
        platform_persistence_port = mock(PlatformPersistencePort.class);
        object_persistence_port = mock(PlatformObjectPersistencePort.class);
        device_persistence_port = mock(DevicePersistencePort.class);
        user_persistence_port = mock(UserPersistencePort.class);
        manage_alerts_use_case = mock(ManageAlertsUseCase.class);
        measurement_persistence_port = mock(ParameterMeasurementPersistencePort.class);
        subscription_persistence_port = mock(SubscriptionPersistencePort.class);
        v1_platform_stats_service = new V1PlatformStatsService(
                platform_persistence_port,
                object_persistence_port,
                device_persistence_port,
                user_persistence_port,
                manage_alerts_use_case,
                measurement_persistence_port,
                subscription_persistence_port
        );
    }

    @Test
    void computeGlobalStats_aggregatesDbCountsAndTrendSeries() {
        UUID platform_id = UUID.randomUUID();
        UserAccount developer = UserAccount.createAccount("Paul", "Martin", "p@acme.io", "paul", "hash", UserRole.DEVELOPER);
        when(platform_persistence_port.findAll()).thenReturn(List.of(
                new Platform(platform_id, developer.id(), "Acme", null, true, Instant.now(), Instant.now(), null),
                new Platform(UUID.randomUUID(), UUID.randomUUID(), "Espace personnel", null, true, Instant.now(), Instant.now(), null)
        ));
        when(user_persistence_port.findAllByRole(UserRole.DEVELOPER)).thenReturn(List.of(developer));
        when(user_persistence_port.findAllByRole(UserRole.INDIVIDUAL)).thenReturn(List.of(
                mockIndividual(true, false)
        ));
        when(object_persistence_port.countByPlatformId(platform_id)).thenReturn(4L);
        when(measurement_persistence_port.sumOccurrenceCountBetween(any(), any())).thenReturn(42L);
        when(manage_alerts_use_case.summary(any())).thenReturn(new AlertSummary(7, 3, 4));
        when(user_persistence_port.countByRoleCreatedBetween(eq(UserRole.INDIVIDUAL), any(), any())).thenReturn(2L);
        when(subscription_persistence_port.findAllActive()).thenReturn(List.of(
                activeSubscription("Business"),
                activeSubscription("Business"),
                activeSubscription("Gratuit")
        ));

        var stats = v1_platform_stats_service.computeGlobalStats();

        assertThat(stats.plateformesActives()).isEqualTo(1);
        assertThat(stats.particuliersActifs()).isEqualTo(1);
        assertThat(stats.objetsSurveilles()).isEqualTo(4);
        assertThat(stats.mesuresAujourdhui()).isEqualTo(42);
        assertThat(stats.alertesAujourdhui()).isEqualTo(7);
        assertThat(stats.volumeMesures30j()).hasSize(30);
        assertThat(stats.croissanceInscriptions30j()).hasSize(30);
        assertThat(stats.repartitionPlans())
                .extracting(RepartitionPlanV1::plan, RepartitionPlanV1::count)
                .containsExactly(
                        org.assertj.core.groups.Tuple.tuple("Business", 2L),
                        org.assertj.core.groups.Tuple.tuple("Gratuit", 1L)
                );

        ArgumentCaptor<AlertFilter> filterCaptor = ArgumentCaptor.forClass(AlertFilter.class);
        verify(manage_alerts_use_case).summary(filterCaptor.capture());
        assertThat(filterCaptor.getValue().platformId()).isNull();
    }

    private static UserAccount mockIndividual(boolean active, boolean suspended) {
        Instant now = Instant.now();
        return UserAccount.restoreAccount(
                UUID.randomUUID(),
                "Jean",
                "Dupont",
                "jean@test.com",
                "jean",
                "hash",
                UserRole.INDIVIDUAL,
                active,
                suspended,
                now,
                now
        );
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
