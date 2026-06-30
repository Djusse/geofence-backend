package com.yowyob.geofence.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class ParameterTest {

    @Test
    void shouldCreateNumericParameter() {
        UUID object_id = UUID.randomUUID();
        NumericParameter parameter = NumericParameter.create(object_id, "temperature", "{\"value\":22.5}", BigDecimal.ONE);

        assertThat(parameter.parameter_type()).isEqualTo(ParameterType.NUMERIC);
        assertThat(parameter.name()).isEqualTo("temperature");
        assertThat(parameter.last_value()).contains("22.5");
        assertThat(parameter.storagePrecision()).isEqualByComparingTo(BigDecimal.ONE);
    }

    @Test
    void shouldRejectNonPositiveStoragePrecision() {
        assertThatThrownBy(() -> NumericParameter.create(
                UUID.randomUUID(), "p", "{}", BigDecimal.ZERO
        )).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void shouldCreateStringParameter() {
        UUID object_id = UUID.randomUUID();
        StringParameter parameter = StringParameter.create(object_id, "status", "{\"value\":\"OK\"}");

        assertThat(parameter.parameter_type()).isEqualTo(ParameterType.STRING);
    }

    @Test
    void shouldCreateGeospatialParameter() {
        UUID object_id = UUID.randomUUID();
        String geo_json = "{\"type\":\"Point\",\"coordinates\":[2.35,48.85]}";
        GeospatialParameter parameter = GeospatialParameter.create(object_id, "location", geo_json);

        assertThat(parameter.parameter_type()).isEqualTo(ParameterType.GEOSPATIAL);
        assertThat(parameter.last_value()).contains("Point");
    }

    @Test
    void shouldUpdateNameAndLastValue() {
        NumericParameter parameter = NumericParameter.create(UUID.randomUUID(), "p1", "{\"v\":1}", BigDecimal.ONE);
        parameter.updateName("p2");
        parameter.updateLastValue("{\"v\":2}");
        assertThat(parameter.name()).isEqualTo("p2");
        assertThat(parameter.last_value()).isEqualTo("{\"v\":2}");
    }

    @Test
    void shouldThrowWhenLastValueIsInvalid() {
        NumericParameter parameter = NumericParameter.create(UUID.randomUUID(), "p1", "{\"v\":1}", BigDecimal.ONE);
        assertThatThrownBy(() -> parameter.updateLastValue(""))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Last value cannot be null or empty");
    }

    @Test
    void shouldAllowMultipleParametersOfSameTypeOnSameObject() {
        UUID object_id = UUID.randomUUID();
        NumericParameter first = NumericParameter.create(object_id, "temp1", "{\"v\":1}", BigDecimal.ONE);
        NumericParameter second = NumericParameter.create(object_id, "temp2", "{\"v\":2}", BigDecimal.ONE);
        assertThat(first.id()).isNotEqualTo(second.id());
        assertThat(first.object_id()).isEqualTo(second.object_id());
    }
}
