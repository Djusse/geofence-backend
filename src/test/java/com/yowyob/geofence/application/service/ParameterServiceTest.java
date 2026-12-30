package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.InactivePlatformObjectException;
import com.yowyob.geofence.domain.exception.ParameterNotFoundException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.model.GeospatialParameter;
import com.yowyob.geofence.domain.model.NumericParameter;
import com.yowyob.geofence.domain.model.ObjectParameter;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.StringParameter;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.out.ParameterPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;import static org.mockito.Mockito.when;

/**
 * Exhaustive unit tests for {@link ParameterService}.
 */
class ParameterServiceTest {

    private PlatformObjectPersistencePort object_persistence;
    private ParameterPersistencePort parameter_persistence;
    private ParameterCacheService parameter_cache;
    private ParameterService service;

    private UUID platform_id;
    private UUID object_id;
    private PlatformObject active_object;

    @BeforeEach
    void setUp() {
        object_persistence = mock(PlatformObjectPersistencePort.class);
        parameter_persistence = mock(ParameterPersistencePort.class);
        parameter_cache = mock(ParameterCacheService.class);
        PlatformPersistencePort platform_persistence = mock(PlatformPersistencePort.class);
        GetActiveSubscriptionUseCase get_active_subscription = mock(GetActiveSubscriptionUseCase.class);

        // Par défaut : pas de limite de paramètres (abonnement illimité)
        IndividualSubscription unlimited_sub = new IndividualSubscription(
                UUID.randomUUID(), UUID.randomUUID(), "Unlimited", BigDecimal.ZERO,
                true, Instant.now().plusSeconds(86400), Instant.now(), Instant.now(), -1, -1
        );
        when(get_active_subscription.getActiveSubscription(any())).thenReturn(Optional.of(unlimited_sub));
        when(platform_persistence.findById(any())).thenAnswer(inv -> {
            UUID pid = inv.getArgument(0);
            return Optional.of(new com.yowyob.geofence.domain.model.Platform(
                    pid, UUID.randomUUID(), "Test", null, true, Instant.now(), Instant.now(), null
            ));
        });
        when(parameter_persistence.countByObjectId(any())).thenReturn(0L);
        PlanLimitsResolver plans_catalog = new PlanLimitsResolver(
                mock(V1PlansCatalog.class), mock(com.yowyob.geofence.domain.port.out.UserPersistencePort.class)
        );

        service = new ParameterService(
                object_persistence, parameter_persistence, parameter_cache,
                platform_persistence, get_active_subscription, plans_catalog
        );

        platform_id = UUID.randomUUID();
        object_id = UUID.randomUUID();
        active_object = new PlatformObject(
                object_id, platform_id, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
    }

    @Test
    void shouldCreateNumericParameter() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(parameter_persistence.save(any(ObjectParameter.class))).thenAnswer(inv -> inv.getArgument(0));

        ObjectParameter parameter = service.createNumericParameter(
                platform_id, object_id, "temp", "{\"value\":20}", BigDecimal.ONE
        );

        assertThat(parameter.parameter_type()).isEqualTo(ParameterType.NUMERIC);
        assertThat(parameter.name()).isEqualTo("temp");
    }

    @Test
    void shouldCreateStringParameter() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(parameter_persistence.save(any(ObjectParameter.class))).thenAnswer(inv -> inv.getArgument(0));

        ObjectParameter parameter = service.createStringParameter(
                platform_id, object_id, "status", "{\"value\":\"OK\"}"
        );

        assertThat(parameter.parameter_type()).isEqualTo(ParameterType.STRING);
    }

    @Test
    void shouldCreateGeospatialParameter() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(parameter_persistence.save(any(ObjectParameter.class))).thenAnswer(inv -> inv.getArgument(0));

        ObjectParameter parameter = service.createGeospatialParameter(
                platform_id, object_id, "loc", "{\"type\":\"Point\",\"coordinates\":[0,0]}"
        );

        assertThat(parameter.parameter_type()).isEqualTo(ParameterType.GEOSPATIAL);
    }

    @Test
    void shouldThrowWhenObjectInactiveOnCreate() {
        PlatformObject inactive = new PlatformObject(
                object_id, platform_id, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        inactive.deactivate();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.createNumericParameter(platform_id, object_id, "p", "{}", BigDecimal.ONE))
                .isInstanceOf(InactivePlatformObjectException.class);
    }

    @Test
    void shouldThrowWhenObjectNotFoundOnCreate() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.createNumericParameter(platform_id, object_id, "p", "{}", BigDecimal.ONE))
                .isInstanceOf(PlatformObjectNotFoundException.class);
    }

    @Test
    void shouldThrowWhenObjectOnWrongPlatformOnCreate() {
        PlatformObject other = PlatformObject.create(UUID.randomUUID(), "Obj", UUID.randomUUID());
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(other));

        assertThatThrownBy(() -> service.createNumericParameter(platform_id, object_id, "p", "{}", BigDecimal.ONE))
                .isInstanceOf(PlatformObjectNotFoundException.class);
    }

    @Test
    void shouldUpdateParameterNameAndValue() {
        UUID parameter_id = UUID.randomUUID();
        NumericParameter parameter = NumericParameter.create(object_id, "p", "{\"v\":1}", BigDecimal.ONE);
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(parameter_persistence.findById(parameter_id)).thenReturn(Optional.of(parameter));
        when(parameter_persistence.save(any(ObjectParameter.class))).thenAnswer(inv -> inv.getArgument(0));

        ObjectParameter renamed = service.updateParameterName(platform_id, object_id, parameter_id, "p2");
        assertThat(renamed.name()).isEqualTo("p2");

        ObjectParameter updated = service.updateParameterValue(platform_id, object_id, parameter_id, "{\"v\":2}");
        assertThat(updated.last_value()).isEqualTo("{\"v\":2}");
    }

    @Test
    void shouldThrowWhenParameterNotFoundOnUpdate() {
        UUID parameter_id = UUID.randomUUID();
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(parameter_persistence.findById(parameter_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateParameterValue(platform_id, object_id, parameter_id, "{}"))
                .isInstanceOf(ParameterNotFoundException.class);
    }

    @Test
    void shouldThrowWhenParameterBelongsToAnotherObject() {
        UUID parameter_id = UUID.randomUUID();
        NumericParameter parameter = NumericParameter.create(UUID.randomUUID(), "p", "{}", java.math.BigDecimal.ONE);
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(parameter_persistence.findById(parameter_id)).thenReturn(Optional.of(parameter));

        assertThatThrownBy(() -> service.updateParameterValue(platform_id, object_id, parameter_id, "{}"))
                .isInstanceOf(ParameterNotFoundException.class)
                .hasMessageContaining("does not belong to object");
    }

    @Test
    void shouldGetParameterWhenFound() {
        UUID parameter_id = UUID.randomUUID();
        StringParameter parameter = StringParameter.create(object_id, "p", "{}");
        when(parameter_persistence.findById(parameter_id)).thenReturn(Optional.of(parameter));
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));

        Optional<ObjectParameter> result = service.getParameter(platform_id, object_id, parameter_id);

        assertThat(result).contains(parameter);
    }

    @Test
    void shouldReturnEmptyWhenParameterOnWrongObject() {
        UUID parameter_id = UUID.randomUUID();
        StringParameter parameter = StringParameter.create(UUID.randomUUID(), "p", "{}");
        when(parameter_persistence.findById(parameter_id)).thenReturn(Optional.of(parameter));

        Optional<ObjectParameter> result = service.getParameter(platform_id, object_id, parameter_id);

        assertThat(result).isEmpty();
    }

    @Test
    void shouldListAllParametersWhenTypeIsNull() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        NumericParameter p1 = NumericParameter.create(object_id, "a", "{}", java.math.BigDecimal.ONE);
        NumericParameter p2 = NumericParameter.create(object_id, "b", "{}", java.math.BigDecimal.ONE);
        when(parameter_persistence.findAllByObjectId(object_id)).thenReturn(List.of(p1, p2));

        List<ObjectParameter> result = service.listParameters(platform_id, object_id, null);

        assertThat(result).hasSize(2);
    }

    @Test
    void shouldListParametersFilteredByType() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        GeospatialParameter geo = GeospatialParameter.create(object_id, "loc", "{}");
        when(parameter_persistence.findAllByObjectIdAndType(object_id, ParameterType.GEOSPATIAL))
                .thenReturn(List.of(geo));

        List<ObjectParameter> result = service.listParameters(platform_id, object_id, ParameterType.GEOSPATIAL);

        assertThat(result).hasSize(1);
        assertThat(result.getFirst().parameter_type()).isEqualTo(ParameterType.GEOSPATIAL);
    }

    @Test
    void shouldAllowMultipleNumericParametersOnSameObject() {
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(active_object));
        when(parameter_persistence.save(any(ObjectParameter.class))).thenAnswer(inv -> inv.getArgument(0));

        ObjectParameter first = service.createNumericParameter(platform_id, object_id, "t1", "{\"v\":1}", BigDecimal.ONE);
        ObjectParameter second = service.createNumericParameter(platform_id, object_id, "t2", "{\"v\":2}", BigDecimal.ONE);

        assertThat(first.id()).isNotEqualTo(second.id());
    }
}
