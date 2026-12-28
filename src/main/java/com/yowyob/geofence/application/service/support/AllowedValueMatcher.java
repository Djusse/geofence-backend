package com.yowyob.geofence.application.service.support;

import com.yowyob.geofence.domain.model.PossibleValue;

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;

/**
 * Finds the allowed value matching a received one: same text, or a synonym.
 *
 * <p>The mobile app and the web form did not use the same words for the phone states ("4G" and
 * "MOBILE_4G", "DECHARGE" and "SUR_BATTERIE"). Installed apps and existing parameters keep their
 * own words, so both are understood here. The value stored is always the one of the parameter.</p>
 */
public final class AllowedValueMatcher {

    private static final List<String> MOBILE_NETWORK =
            List.of("mobile", "mobile_4g", "4g", "mobile_5g", "5g", "mobile_3g", "3g", "2g");
    private static final List<String> ON_BATTERY = List.of("sur_batterie", "decharge");
    private static final List<String> OFFLINE = List.of("hors_ligne", "aucune");

    /** Received value → accepted equivalents, best first. */
    private static final Map<String, List<String>> SYNONYMS = Map.ofEntries(
            Map.entry("mobile", MOBILE_NETWORK),
            Map.entry("4g", List.of("mobile_4g", "mobile")),
            Map.entry("5g", List.of("mobile_5g", "mobile")),
            Map.entry("3g", List.of("mobile_3g", "mobile")),
            Map.entry("2g", List.of("mobile")),
            Map.entry("sur_batterie", ON_BATTERY),
            Map.entry("decharge", ON_BATTERY),
            Map.entry("faible", ON_BATTERY),
            Map.entry("hors_ligne", OFFLINE),
            Map.entry("aucune", OFFLINE)
    );

    private AllowedValueMatcher() {
    }

    public static Optional<String> match(String received, List<PossibleValue> allowed) {
        String normalized = received.trim().toLowerCase(Locale.ROOT);
        return Stream.concat(Stream.of(normalized), SYNONYMS.getOrDefault(normalized, List.of()).stream())
                .flatMap(candidate -> allowed.stream().filter(value -> value.normalized().equals(candidate)))
                .map(PossibleValue::value)
                .findFirst();
    }
}
