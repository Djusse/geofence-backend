package com.yowyob.geofence.application.service;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Reads optional mobile mapping hints from template {@code parameter_types} JSON.
 */
public final class TemplateParameterHintResolver {

    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();

    public record Hint(String capteurMobileId, List<String> valeursAutorisees, String unite) {
        public Hint {
            capteurMobileId = capteurMobileId == null || capteurMobileId.isBlank() ? null : capteurMobileId.trim();
            valeursAutorisees = valeursAutorisees == null ? List.of() : List.copyOf(valeursAutorisees);
            unite = unite == null || unite.isBlank() ? null : unite.trim();
        }
    }

    private TemplateParameterHintResolver() {
    }

    public static Hint findHint(String parameterTypesJson, String parameterName) {
        if (parameterTypesJson == null || parameterTypesJson.isBlank() || parameterName == null) {
            return new Hint(null, List.of(), null);
        }
        try {
            List<Map<String, Object>> definitions = OBJECT_MAPPER.readValue(
                    parameterTypesJson, new TypeReference<>() {}
            );
            String target = MobileQrConfigBuilder.normalizeParametreNom(parameterName);
            for (Map<String, Object> definition : definitions) {
                Object nom = definition.get("nom");
                if (!(nom instanceof String definitionName)) {
                    continue;
                }
                if (!MobileQrConfigBuilder.normalizeParametreNom(definitionName).equals(target)) {
                    continue;
                }
                return new Hint(
                        readString(definition.get("capteurMobileId")),
                        readStringList(definition.get("valeursAutorisees")),
                        readString(definition.get("unite"))
                );
            }
        } catch (Exception ignored) {
            return new Hint(null, List.of(), null);
        }
        return new Hint(null, List.of(), null);
    }

    @SuppressWarnings("unchecked")
    private static List<String> readStringList(Object value) {
        if (!(value instanceof List<?> list)) {
            return List.of();
        }
        return list.stream()
                .filter(String.class::isInstance)
                .map(String.class::cast)
                .map(item -> item.trim())
                .filter(item -> !item.isEmpty())
                .toList();
    }

    private static String readString(Object value) {
        if (!(value instanceof String string)) {
            return null;
        }
        String trimmed = string.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }
}
