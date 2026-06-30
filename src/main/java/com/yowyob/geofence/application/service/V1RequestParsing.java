package com.yowyob.geofence.application.service;

import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlageDateV1;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Parses loosely typed JSON maps from {@code /v1} request bodies.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
final class V1RequestParsing {

    private V1RequestParsing() {
    }

    static PlageDateV1 parsePlageDate(Map<String, Object> body, String key) {
        Object raw = body.get(key);
        if (!(raw instanceof Map<?, ?> map)) {
            throw new IllegalArgumentException(key + " est requis.");
        }
        String debut = stringValue(map.get("debut"), key + ".debut");
        String fin = stringValue(map.get("fin"), key + ".fin");
        return new PlageDateV1(Instant.parse(debut), Instant.parse(fin));
    }

    static List<UUID> parseUuidList(Object raw, String field) {
        if (raw == null) {
            return List.of();
        }
        if (!(raw instanceof List<?> list)) {
            throw new IllegalArgumentException(field + " doit être une liste.");
        }
        List<UUID> ids = new ArrayList<>();
        for (Object item : list) {
            ids.add(UUID.fromString(String.valueOf(item)));
        }
        return ids;
    }

    static boolean boolOrDefault(Map<String, Object> body, String key, boolean default_value) {
        Object value = body.get(key);
        return value instanceof Boolean bool ? bool : default_value;
    }

    static int intOrDefault(Map<String, Object> body, String key, int default_value) {
        Object value = body.get(key);
        return value instanceof Number number ? number.intValue() : default_value;
    }

    static String stringOrNull(Map<String, Object> body, String key) {
        Object value = body.get(key);
        return value == null ? null : String.valueOf(value);
    }

    private static String stringValue(Object value, String field) {
        if (value == null || String.valueOf(value).isBlank()) {
            throw new IllegalArgumentException(field + " est requis.");
        }
        return String.valueOf(value);
    }
}
