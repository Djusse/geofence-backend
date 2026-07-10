package com.yowyob.geofence.application.service;

import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class TemplateParameterHintResolverTest {

    @Test
    void readsCapteurMobileIdAndValeursFromTemplateJson() {
        String json = """
                [
                  {
                    "nom": "Position",
                    "type": "GEOSPATIAL",
                    "obligatoire": true,
                    "capteurMobileId": "gps_position"
                  },
                  {
                    "nom": "État moteur",
                    "type": "CHAINE",
                    "obligatoire": false,
                    "valeursAutorisees": ["ON", "OFF"]
                  }
                ]
                """;

        TemplateParameterHintResolver.Hint position = TemplateParameterHintResolver.findHint(json, "Position");
        assertThat(position.capteurMobileId()).isEqualTo("gps_position");

        TemplateParameterHintResolver.Hint etat = TemplateParameterHintResolver.findHint(json, "Etat moteur");
        assertThat(etat.valeursAutorisees()).containsExactly("ON", "OFF");
    }
}
