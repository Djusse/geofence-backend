package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class MobileQrConfigBuilderTest {

    private static final UUID OBJECT_ID = UUID.fromString("550e8400-e29b-41d4-a716-446655440000");
    private static final String LIEN = "https://api.geofence.io/v1/mesures/"
            + OBJECT_ID + "?apiKey=dev_test_key";

    @Test
    void mapsPositionAndEtatMoteurLikeVehiculeTemplate() {
        UUID positionId = UUID.randomUUID();
        UUID etatId = UUID.randomUUID();

        Map<String, Object> payload = MobileQrConfigBuilder.build(
                OBJECT_ID,
                "Camion 42",
                LIEN,
                List.of(
                        new MobileQrConfigBuilder.ParameterSource(
                                positionId, "Position", ParameterType.GEOSPATIAL, null, List.of(), null
                        ),
                        new MobileQrConfigBuilder.ParameterSource(
                                etatId,
                                "État moteur",
                                ParameterType.STRING,
                                null,
                                List.of("ON", "OFF"),
                                null
                        )
                ),
                Instant.parse("2026-07-05T12:00:00Z")
        );

        assertThat(payload.get("v")).isEqualTo(1);
        assertThat(payload.get("schema")).isEqualTo("geofence-mobile-config");
        assertThat(payload.get("lienEnvoi")).isEqualTo(LIEN);

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> catalogue = (List<Map<String, Object>>) payload.get("capteursCatalogue");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> fictifs = (List<Map<String, Object>>) payload.get("capteursFictifs");

        assertThat(catalogue).hasSize(1);
        assertThat(catalogue.getFirst().get("capteurId")).isEqualTo("gps_position");
        assertThat(catalogue.getFirst().get("parametreId")).isEqualTo(positionId.toString());

        assertThat(fictifs).hasSize(1);
        assertThat(fictifs.getFirst().get("parametreNom")).isEqualTo("État moteur");
        assertThat(fictifs.getFirst().get("valeursPossibles")).isEqualTo(List.of("ON", "OFF"));
    }

    @Test
    void prefersExplicitCapteurMobileId() {
        Map<String, Object> payload = MobileQrConfigBuilder.build(
                OBJECT_ID,
                "Camion 42",
                LIEN,
                List.of(
                        new MobileQrConfigBuilder.ParameterSource(
                                UUID.randomUUID(),
                                "Position",
                                ParameterType.GEOSPATIAL,
                                "gps_position",
                                List.of(),
                                null
                        ),
                        new MobileQrConfigBuilder.ParameterSource(
                                UUID.randomUUID(),
                                "Vitesse",
                                ParameterType.NUMERIC,
                                "gps_vitesse",
                                List.of(),
                                null
                        )
                )
        );

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> catalogue = (List<Map<String, Object>>) payload.get("capteursCatalogue");
        assertThat(catalogue).extracting(entry -> entry.get("capteurId"))
                .containsExactly("gps_position", "gps_vitesse");
        assertThat(payload.get("capteursFictifs")).isEqualTo(List.of());
    }

    @Test
    void carriesTheAlertLimitsSoThePhoneSimulatesAroundThem() {
        UUID id = UUID.randomUUID();
        SimpleThresholdRule rule = SimpleThresholdRule.create(id, new BigDecimal("200"), new BigDecimal("800"), true, true);
        SimpleThresholdRule onlyAbove = SimpleThresholdRule.create(id, new BigDecimal("5"), new BigDecimal("45"), false, true);

        Map<String, Object> payload = MobileQrConfigBuilder.build(OBJECT_ID, "Cuve", LIEN, List.of(
                new MobileQrConfigBuilder.ParameterSource(
                        id, "Pression", ParameterType.NUMERIC, null, List.of(), "bar", AlertLimits.of(rule, null)),
                new MobileQrConfigBuilder.ParameterSource(
                        id, "Vitesse", ParameterType.NUMERIC, null, List.of(), null, AlertLimits.of(onlyAbove, null)),
                new MobileQrConfigBuilder.ParameterSource(id, "Débit", ParameterType.NUMERIC, null, List.of(), null)
        ));

        @SuppressWarnings("unchecked")
        List<Map<String, Object>> fictifs = (List<Map<String, Object>>) payload.get("capteursFictifs");
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> catalogue = (List<Map<String, Object>>) payload.get("capteursCatalogue");
        assertThat(fictifs.get(0).get("limites"))
                .isEqualTo(Map.of("min", new BigDecimal("200"), "max", new BigDecimal("800")));
        assertThat(catalogue.getFirst().get("limites")).isEqualTo(Map.of("max", new BigDecimal("45")));
        assertThat(fictifs.get(1)).doesNotContainKey("limites");
    }

    @Test
    void normalizesAccentedParameterNames() {
        assertThat(MobileQrConfigBuilder.normalizeParametreNom("État moteur")).isEqualTo("etat_moteur");
        assertThat(MobileQrConfigBuilder.normalizeParametreNom("Position GPS")).isEqualTo("position_gps");
    }
}
