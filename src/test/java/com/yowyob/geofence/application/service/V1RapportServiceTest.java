package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.AlertSummary;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class V1RapportServiceTest {

    @Mock
    private PlatformPersistencePort platform_persistence_port;
    @Mock
    private V1PlatformContextService v1_platform_context_service;
    @Mock
    private ManagePlatformObjectUseCase manage_platform_object_use_case;
    @Mock
    private ParameterPersistencePort parameter_persistence_port;
    @Mock
    private ParameterMeasurementPersistencePort measurement_persistence_port;
    @Mock
    private ManageAlertsUseCase manage_alerts_use_case;

    private V1ExportService v1_export_service;
    private V1RapportService v1_rapport_service;

    @BeforeEach
    void setUp() {
        v1_export_service = new V1ExportService(
                v1_platform_context_service,
                platform_persistence_port,
                manage_platform_object_use_case,
                parameter_persistence_port,
                measurement_persistence_port
        );
        v1_rapport_service = new V1RapportService(
                v1_export_service,
                v1_platform_context_service,
                manage_platform_object_use_case,
                parameter_persistence_port,
                measurement_persistence_port,
                manage_alerts_use_case
        );
    }

    @Test
    void generer_globalScope_aggregatesAllPlatformsForSuperAdmin() {
        UUID user_id = UUID.randomUUID();
        UUID platform_a = UUID.randomUUID();
        UUID platform_b = UUID.randomUUID();
        Instant now = Instant.now();

        when(platform_persistence_port.findAll()).thenReturn(List.of(
                platform(platform_a),
                platform(platform_b)
        ));
        when(manage_platform_object_use_case.listObjects(platform_a)).thenReturn(List.of());
        when(manage_platform_object_use_case.listObjects(platform_b)).thenReturn(List.of());
        when(manage_alerts_use_case.summary(any())).thenReturn(new AlertSummary(0, 0, 0));
        when(manage_alerts_use_case.list(any(), eq(0), eq(10_000))).thenReturn(List.of());

        var rapport = v1_rapport_service.generer(
                user_id,
                UserRole.SUPER_ADMIN,
                null,
                Map.of(
                        "portee", "global",
                        "plageDate", Map.of(
                                "debut", now.minusSeconds(86400).toString(),
                                "fin", now.toString()
                        ),
                        "inclureSeries", false
                )
        );

        assertThat(rapport.portee()).isEqualTo("global");
        assertThat(rapport.statistiques().nombreMesures()).isZero();
        assertThat(rapport.statistiques().objetsConcernes()).isZero();
    }

    @Test
    void generer_rejectsGlobalScopeForDeveloper() {
        assertThatThrownBy(() -> v1_rapport_service.generer(
                UUID.randomUUID(),
                UserRole.DEVELOPER,
                UUID.randomUUID(),
                Map.of(
                        "portee", "global",
                        "plageDate", Map.of(
                                "debut", Instant.now().minusSeconds(3600).toString(),
                                "fin", Instant.now().toString()
                        )
                )
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("super administrateur");
    }

    @Test
    void generer_rejectsUtilisateurScopeForSuperAdmin() {
        assertThatThrownBy(() -> v1_rapport_service.generer(
                UUID.randomUUID(),
                UserRole.SUPER_ADMIN,
                null,
                Map.of(
                        "portee", "utilisateur",
                        "plageDate", Map.of(
                                "debut", Instant.now().minusSeconds(3600).toString(),
                                "fin", Instant.now().toString()
                        )
                )
        )).isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("super administrateur");
    }

    private static Platform platform(UUID id) {
        return new Platform(
                id,
                UUID.randomUUID(),
                "Platform",
                "desc",
                true,
                Instant.now(),
                Instant.now(),
                null
        );
    }
}
