package com.yowyob.geofence.application.i18n;

import org.junit.jupiter.api.Test;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.regex.Pattern;

import static org.assertj.core.api.Assertions.assertThat;

class MessagesTest {

    private static final Pattern SLOT = Pattern.compile("\\{\\d+}");

    @Test
    void translatesFixedTextsBothWays() {
        assertThat(Messages.translate("Email ou mot de passe incorrect.", Messages.Lang.EN))
                .isEqualTo("Incorrect email or password.");
        assertThat(Messages.translate("polygon area is required", Messages.Lang.FR))
                .isEqualTo("La surface du polygone est obligatoire");
    }

    @Test
    void keepsTheVariablePartsOfAMessage() {
        assertThat(Messages.translate("L'objet 'Camion $1' a quitté la zone circulaire autorisée 'Dépôt' (120 m du centre, rayon 100 m)",
                Messages.Lang.EN))
                .isEqualTo("Object 'Camion $1' left the allowed circular zone 'Dépôt' (120 m from the centre, radius 100 m)");
        assertThat(Messages.translate("L'objet 'Camion' a quitté la zone polygonale autorisée", Messages.Lang.EN))
                .isEqualTo("Object 'Camion' left the allowed polygon zone");
        assertThat(Messages.translate(
                "Objet 'Frigo' : la valeur 9 du paramètre 'temp' dépasse le maximum 8 pendant la plage nuit",
                Messages.Lang.EN))
                .isEqualTo("Object 'Frigo': value 9 of parameter 'temp' exceeds the maximum 8 during the nuit time slot");
    }

    @Test
    void leavesUnknownTextAndMissingPreferenceAlone() {
        assertThat(Messages.translate("Description saisie par le superAdmin", Messages.Lang.EN))
                .isEqualTo("Description saisie par le superAdmin");
        assertThat(Messages.translate("Alerte introuvable.", null)).isEqualTo("Alerte introuvable.");
        assertThat(Messages.translate(null, Messages.Lang.EN)).isNull();
        assertThat(Messages.fromTag(null)).isNull();
        assertThat(Messages.fromTag("en-GB,en;q=0.9")).isEqualTo(Messages.Lang.EN);
        assertThat(Messages.fromTag("fr")).isEqualTo(Messages.Lang.FR);
    }

    @Test
    void everyCatalogueRowHasBothLanguagesWithTheSameSlots() throws Exception {
        try (var reader = new BufferedReader(new InputStreamReader(
                getClass().getResourceAsStream("/i18n/messages.tsv"), StandardCharsets.UTF_8))) {
            List<String> rows = reader.lines().filter(line -> !line.startsWith("#") && !line.isBlank()).toList();
            assertThat(rows).isNotEmpty().allSatisfy(row -> {
                String[] columns = row.split("\t");
                assertThat(columns).hasSize(2);
                assertThat(slots(columns[0])).isEqualTo(slots(columns[1]));
            });
        }
    }

    private static List<String> slots(String text) {
        return SLOT.matcher(text).results().map(result -> result.group()).sorted().toList();
    }
}
