package com.yowyob.geofence.infrastructure.adapter.out.vendor;

import com.yowyob.geofence.domain.exception.VendorApiException;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Built-in fake manufacturer ({@code demo://capteurs}): the whole procedure can be tried and
 * shown before a real sensor is available. Its answers look like a real API's, one simulated
 * measurement per minute, and involve no network call.
 */
final class DemoVendorApi {

    static final String SCHEME = "demo://";
    private static final Pattern READINGS = Pattern.compile("/devices/([^/]+)/readings");
    private static final Map<String, Double> SENSORS = new LinkedHashMap<>();

    static {
        SENSORS.put("DEMO-001", 4.0);
        SENSORS.put("DEMO-002", 21.0);
        SENSORS.put("DEMO-003", -18.0);
    }

    private DemoVendorApi() {
    }

    static Object get(String path, Instant now) {
        if ("/devices".equals(path)) {
            List<Object> devices = new ArrayList<>();
            SENSORS.forEach((id, base) -> devices.add(Map.of("id", id, "name", "Demo sensor " + id.substring(5))));
            return Map.of("devices", devices);
        }
        Matcher matcher = READINGS.matcher(path);
        Double base = matcher.matches() ? SENSORS.get(matcher.group(1)) : null;
        if (base == null) {
            throw new VendorApiException(VendorApiException.Kind.NOT_FOUND,
                    "L'API du fabricant ne connaît pas cette adresse ou ce capteur (404).");
        }
        List<Object> readings = new ArrayList<>();
        Instant minute = now.truncatedTo(ChronoUnit.MINUTES);
        for (int i = 4; i >= 0; i--) {
            Instant time = minute.minus(i, ChronoUnit.MINUTES);
            double wave = Math.sin(time.getEpochSecond() / 60.0 / 5);
            Map<String, Object> reading = new LinkedHashMap<>();
            reading.put("time", time.toString());
            reading.put("temperature", round(base + 1.5 * wave));
            reading.put("humidity", round(55 + 8 * wave));
            reading.put("battery", 87);
            readings.add(reading);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("id", matcher.group(1));
        body.put("readings", readings);
        return body;
    }

    private static double round(double value) {
        return Math.round(value * 10) / 10.0;
    }
}
