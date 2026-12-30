package com.yowyob.geofence.application.service.support;

import com.yowyob.geofence.domain.model.PossibleValue;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;
import java.util.UUID;
import java.util.stream.Stream;

import static org.assertj.core.api.Assertions.assertThat;

class AllowedValueMatcherTest {

    /** Every state a phone can send (old and new app) against the old and new web lists. */
    @ParameterizedTest
    @CsvSource({
            "wifi,         WIFI|MOBILE_4G|MOBILE_3G|HORS_LIGNE,       WIFI",
            "4G,           WIFI|MOBILE_4G|MOBILE_3G|HORS_LIGNE,       MOBILE_4G",
            "MOBILE,       WIFI|MOBILE_4G|MOBILE_3G|HORS_LIGNE,       MOBILE_4G",
            "AUCUNE,       WIFI|MOBILE_4G|MOBILE_3G|HORS_LIGNE,       HORS_LIGNE",
            "4G,           WIFI|MOBILE,                               MOBILE",
            "MOBILE,       WIFI|MOBILE,                               MOBILE",
            "DECHARGE,     EN_CHARGE|SUR_BATTERIE|PLEINE|FAIBLE,      SUR_BATTERIE",
            "SUR_BATTERIE, EN_CHARGE|DECHARGE|PLEINE,                 DECHARGE",
            "FAIBLE,       EN_CHARGE|SUR_BATTERIE|PLEINE|FAIBLE,      FAIBLE",
            "FAIBLE,       EN_CHARGE|DECHARGE|PLEINE,                 DECHARGE",
            "4G,           WIFI|MOBILE_3G,                            ",
            "INCONNUE,     EN_CHARGE|SUR_BATTERIE|PLEINE|FAIBLE,      ",
            "ouvert,       OUVERT|FERME,                              OUVERT",
    })
    void findsTheParameterOwnValue(String received, String allowed, String expected) {
        UUID parameter = UUID.randomUUID();
        List<PossibleValue> values = Stream.of(allowed.split("\\|"))
                .map(value -> PossibleValue.create(parameter, value, false)).toList();

        assertThat(AllowedValueMatcher.match(received, values).orElse(null)).isEqualTo(expected);
    }
}
