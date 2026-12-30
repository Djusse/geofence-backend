package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ParameterMeasurement;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.MesureV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class V1ObjetMesureHistoriqueControllerTest {

    private static final Instant START = Instant.parse("2026-12-01T00:00:00Z");

    private final ManagePlatformObjectUseCase objects = mock(ManagePlatformObjectUseCase.class);
    private final ParameterPersistencePort parameters = mock(ParameterPersistencePort.class);
    private final ParameterMeasurementPersistencePort measurements = mock(ParameterMeasurementPersistencePort.class);
    private final V1PlatformContextService context = mock(V1PlatformContextService.class);
    private final ServerWebExchange exchange = mock(ServerWebExchange.class);
    private final V1ObjetMesureHistoriqueController controller =
            new V1ObjetMesureHistoriqueController(objects, parameters, measurements, context);

    private final UUID platform_id = UUID.randomUUID();
    private final UUID object_id = UUID.randomUUID();

    @BeforeEach
    void setUp() {
        UUID user_id = UUID.randomUUID();
        when(exchange.getAttribute(anyString()))
                .thenReturn(new V1Authentication(user_id, UserRole.INDIVIDUAL, platform_id, null));
        when(context.resolvePlatformId(user_id, UserRole.INDIVIDUAL, platform_id)).thenReturn(platform_id);
        when(objects.getObject(platform_id, object_id)).thenReturn(Optional.of(mock(PlatformObject.class)));
    }

    @Test
    void historyAsksForTheMostRecentReadingsAndCapsTheLimit() {
        UUID parameter_id = parameter();
        when(measurements.findLastBetween(parameter_id, START, START.plusSeconds(60), 1000))
                .thenReturn(List.of(measurement(parameter_id, 8), measurement(parameter_id, 8)));

        assertThat(history(parameter_id, false)).extracting(MesureV1::valeur)
                .containsExactly(BigDecimal.valueOf(8), BigDecimal.valueOf(8));
    }

    @Test
    void historyCanSampleTheWholePeriod() {
        UUID parameter_id = parameter();
        when(measurements.findSampledBetween(parameter_id, START, START.plusSeconds(60), 1000))
                .thenReturn(List.of(measurement(parameter_id, 1)));

        assertThat(history(parameter_id, true)).extracting(MesureV1::valeur).containsExactly(BigDecimal.ONE);
    }

    private List<MesureV1> history(UUID parameter_id, boolean echantillonnage) {
        return controller.history(exchange, object_id, parameter_id, START.toString(),
                START.plusSeconds(60).toString(), 5000, echantillonnage).block().getBody();
    }

    @Test
    void latestReturnsOneValuePerMeasuredParameter() {
        UUID measured = parameter();
        NumericParameter first = parameters.findById(measured).map(NumericParameter.class::cast).orElseThrow();
        NumericParameter silent = NumericParameter.create(object_id, "Batterie", null, BigDecimal.ONE);
        when(parameters.findAllByObjectId(object_id)).thenReturn(List.of(first, silent));
        when(measurements.findLatestByParameterId(measured)).thenReturn(Optional.of(measurement(measured, 4)));

        List<MesureV1> latest = controller.latest(exchange, object_id).block().getBody();

        assertThat(latest).extracting(MesureV1::parametreId).containsExactly(measured);
    }

    @Test
    void latestRefusesTheObjectOfSomeoneElse() {
        assertThatThrownBy(() -> controller.latest(exchange, UUID.randomUUID()))
                .isInstanceOf(ResponseStatusException.class);
    }

    private UUID parameter() {
        NumericParameter parameter = NumericParameter.create(object_id, "Vitesse", null, BigDecimal.ONE);
        when(parameters.findById(parameter.id())).thenReturn(Optional.of(parameter));
        return parameter.id();
    }

    private static ParameterMeasurement measurement(UUID parameter_id, int i) {
        return new ParameterMeasurement(UUID.randomUUID(), parameter_id, ParameterType.NUMERIC,
                BigDecimal.valueOf(i), null, null, null, START.plusSeconds(i), 1);
    }
}
