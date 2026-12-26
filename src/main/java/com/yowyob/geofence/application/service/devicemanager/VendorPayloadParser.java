package com.yowyob.geofence.application.service.devicemanager;

import com.yowyob.geofence.domain.model.devicemanager.ConnectorSettings;
import com.yowyob.geofence.domain.model.devicemanager.ModelMeasure;
import com.yowyob.geofence.domain.model.devicemanager.SensorReading;

import java.math.BigDecimal;
import java.time.DateTimeException;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Turns any manufacturer's JSON into readings, following a connector and a sensor model. */
public final class VendorPayloadParser {

    private static final Pattern LEADING_NUMBER = Pattern.compile("^\\s*([+-]?\\d+(?:[.,]\\d+)?(?:[eE][+-]?\\d+)?)");
    private static final List<DateTimeFormatter> LOCAL_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE_TIME,
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm[:ss][.SSS]"),
            DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm[:ss]")
    );

    private VendorPayloadParser() {
    }

    /** Raw measurement records; {@code {id}} in the path is replaced by the sensor identifier. */
    public static List<Object> records(ConnectorSettings settings, Object payload, String externalId) {
        String path = settings.recordsPath();
        if (path != null && path.contains("{id}")) {
            if (externalId == null) {
                return List.of();
            }
            String key = "['" + externalId + "']";
            path = path.replace(".{id}", key).replace("['{id}']", key).replace("{id}", key);
        }
        return JsonPathReader.readList(payload, path);
    }

    /** Keeps the records of one sensor when a response mixes several of them. */
    public static List<Object> recordsOf(ConnectorSettings settings, Object payload, String externalId) {
        List<Object> records = records(settings, payload, externalId);
        if (settings.recordDeviceIdPath() == null || settings.recordDeviceIdPath().isBlank()) {
            return records;
        }
        return records.stream()
                .filter(record -> externalId.equalsIgnoreCase(text(JsonPathReader.read(record, settings.recordDeviceIdPath()))))
                .toList();
    }

    /**
     * Readings, oldest first. Records without a date cannot be ordered: only the last one is
     * kept, with a {@code null} timestamp.
     */
    public static List<SensorReading> readings(
            ConnectorSettings settings, List<ModelMeasure> measures, String batteryPath, List<Object> records
    ) {
        List<SensorReading> dated = new ArrayList<>();
        SensorReading undated = null;
        for (Object record : records) {
            Map<String, Object> values = new LinkedHashMap<>();
            for (ModelMeasure measure : measures) {
                Object value = value(measure, record);
                if (value != null) {
                    values.put(measure.key(), value);
                }
            }
            BigDecimal battery = isBlank(batteryPath) ? null : number(JsonPathReader.read(record, batteryPath));
            Instant timestamp = isBlank(settings.timestampPath())
                    ? null
                    : timestamp(JsonPathReader.read(record, settings.timestampPath()), settings.timezone());
            SensorReading reading = new SensorReading(
                    timestamp, values, battery == null ? null : Math.clamp(battery.longValue(), 0, 100)
            );
            if (timestamp == null) undated = reading;
            else dated.add(reading);
        }
        if (dated.isEmpty()) {
            return undated == null ? List.of() : List.of(undated);
        }
        dated.sort(Comparator.comparing(SensorReading::timestamp));
        return dated;
    }

    static Object value(ModelMeasure measure, Object record) {
        Object raw = JsonPathReader.read(record, measure.path());
        return switch (measure.type()) {
            case STRING -> raw instanceof Map || raw instanceof List ? null : text(raw);
            case NUMERIC -> scale(measure, number(raw));
            case GEOSPATIAL -> {
                BigDecimal lat = number(raw);
                BigDecimal lng = number(JsonPathReader.read(record, measure.longitudePath()));
                yield lat == null || lng == null ? null : Map.of("lat", lat, "lng", lng);
            }
        };
    }

    private static BigDecimal scale(ModelMeasure measure, BigDecimal value) {
        if (value == null) {
            return null;
        }
        BigDecimal scaled = measure.factor() == null ? value : value.multiply(measure.factor());
        return measure.offset() == null ? scaled : scaled.add(measure.offset());
    }

    /** Accepts 4.2, "4.2", "4,2", "4.2 °C" and booleans. */
    static BigDecimal number(Object raw) {
        if (raw instanceof Number number) {
            String text = number.toString();
            return "NaN".equals(text) || text.endsWith("Infinity") ? null : new BigDecimal(text);
        }
        if (raw instanceof Boolean flag) {
            return flag ? BigDecimal.ONE : BigDecimal.ZERO;
        }
        if (raw instanceof String text) {
            Matcher matcher = LEADING_NUMBER.matcher(text);
            return matcher.find() ? new BigDecimal(matcher.group(1).replace(',', '.')) : null;
        }
        return null;
    }

    static String text(Object raw) {
        return raw == null ? null : String.valueOf(raw);
    }

    /** Accepts epoch seconds or milliseconds, ISO dates and the usual local formats. */
    static Instant timestamp(Object raw, String timezone) {
        if (raw == null) {
            return null;
        }
        String text = String.valueOf(raw).trim();
        try {
            if (text.matches("\\d{9,19}(\\.\\d+)?([eE]\\d+)?") || raw instanceof Number) {
                long epoch = new BigDecimal(text).longValue();
                // 1e11 seconds is the year 5138: anything above is milliseconds or finer.
                while (epoch > 100_000_000_000_000L) {
                    epoch /= 1000;
                }
                return epoch > 100_000_000_000L ? Instant.ofEpochMilli(epoch) : Instant.ofEpochSecond(epoch);
            }
            return OffsetDateTime.parse(text).toInstant();
        } catch (DateTimeException | ArithmeticException | NumberFormatException e) {
            // Not an offset date: try the other formats below.
        }
        try {
            return ZonedDateTime.parse(text, DateTimeFormatter.RFC_1123_DATE_TIME).toInstant();
        } catch (DateTimeException e) {
            // Same.
        }
        ZoneId zone = ZoneId.of(isBlank(timezone) ? "UTC" : timezone);
        for (DateTimeFormatter format : LOCAL_FORMATS) {
            try {
                return LocalDateTime.parse(text, format).atZone(zone).toInstant();
            } catch (DateTimeException e) {
                // Next format.
            }
        }
        try {
            return LocalDate.parse(text).atStartOfDay(zone).toInstant();
        } catch (DateTimeException e) {
            return null;
        }
    }

    private static boolean isBlank(String value) {
        return value == null || value.isBlank();
    }
}
