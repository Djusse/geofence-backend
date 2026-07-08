package com.yowyob.geofence.domain.model;

import com.yowyob.geofence.domain.exception.InvalidRuleConfigurationException;
import org.junit.jupiter.api.Test;

import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class PossibleValueTest {

    @Test
    void shouldCreateValidValueAndNormalize() {
        PossibleValue v = PossibleValue.create(UUID.randomUUID(), "  Marche  ", true);
        assertThat(v.value()).isEqualTo("Marche");
        assertThat(v.normalized()).isEqualTo("marche");
        assertThat(v.triggersAlert()).isTrue();
    }

    @Test
    void shouldRejectBlankValue() {
        assertThatThrownBy(() -> PossibleValue.create(UUID.randomUUID(), "   ", false))
                .isInstanceOf(InvalidRuleConfigurationException.class);
    }

    @Test
    void shouldRejectTooLongValue() {
        String tooLong = "a".repeat(101);
        assertThatThrownBy(() -> PossibleValue.create(UUID.randomUUID(), tooLong, false))
                .isInstanceOf(InvalidRuleConfigurationException.class)
                .hasMessageContaining("100");
    }

    @Test
    void shouldRejectForbiddenCharacters() {
        assertThatThrownBy(() -> PossibleValue.create(UUID.randomUUID(), "bad$value", false))
                .isInstanceOf(InvalidRuleConfigurationException.class);
    }

    @Test
    void shouldAcceptAccentsDigitsDashUnderscore() {
        assertThat(PossibleValue.create(UUID.randomUUID(), "Arrêt_2-bis", false).value())
                .isEqualTo("Arrêt_2-bis");
    }
}
