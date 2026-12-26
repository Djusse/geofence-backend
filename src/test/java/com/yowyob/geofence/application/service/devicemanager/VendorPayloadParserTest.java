package com.yowyob.geofence.application.service.devicemanager;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.model.ParameterType;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorSettings;
import com.yowyob.geofence.domain.model.devicemanager.ModelMeasure;
import com.yowyob.geofence.domain.model.devicemanager.SensorReading;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class VendorPayloadParserTest {

    private static Object json(String text) throws Exception {
        return new ObjectMapper().readValue(text.replace('`', '"'), Object.class);
    }

    private static ConnectorSettings settings(String records, String deviceId, String date, String zone) {
        return new ConnectorSettings(null, null, null, null, "/x", records, deviceId, date, zone);
    }

    private static ModelMeasure numeric(String key, String path) {
        return new ModelMeasure(key, key, ParameterType.NUMERIC, null, path, null, null, null);
    }

    @Test
    void readsPathsOfEveryShape() throws Exception {
        Object doc = json("{`a`:{`b.c`:[{`v`:1},{`v`:2}]},`r`:[{`type`:`temp`,`value`:4.2},{`type`:`hum`,`value`:60}],"
                + "`d`:{`x`:{`n`:1},`y`:{`n`:2}}}");
        assertThat(JsonPathReader.read(doc, "$.a['b.c'][1].v")).isEqualTo(2);
        assertThat(JsonPathReader.read(doc, "a['b.c'][-1].v")).isEqualTo(2);
        assertThat(JsonPathReader.read(doc, "r[type=hum].value")).isEqualTo(60);
        assertThat(JsonPathReader.readList(doc, "d[*]")).hasSize(2);
        assertThat(JsonPathReader.readList(doc, "r[*].value")).containsExactly(4.2, 60);
        assertThat(JsonPathReader.read(doc, "missing.deep[3].x")).isNull();
        assertThat(JsonPathReader.read(doc, "")).isSameAs(doc);
        assertThatThrownBy(() -> JsonPathReader.validate("a[")).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void everyLeafPathReadsBackItsOwnValue() throws Exception {
        Object doc = json("{`a`:{`b.c`:[{`v`:1}],`d e`:true},`list`:[{`x`:`y`}]}");
        Map<String, Object> leaves = JsonPathReader.leaves(doc);
        assertThat(leaves).hasSize(3);
        leaves.forEach((path, value) -> assertThat(JsonPathReader.read(doc, path)).isEqualTo(value));
        assertThat(JsonPathReader.listPaths(doc)).contains("list", "a['b.c']");
    }

    @Test
    void convertsValuesUnitsAndPositions() throws Exception {
        Object doc = json("{`t`:412,`h`:`55,5 %`,`door`:true,`s`:`ok`,`lat`:3.86,`lon`:`11.52`,`bat`:87.4}");
        List<ModelMeasure> measures = List.of(
                new ModelMeasure("t", "t", ParameterType.NUMERIC, "°C", "t", null, new BigDecimal("0.01"), new BigDecimal("-1")),
                numeric("h", "h"), numeric("door", "door"),
                new ModelMeasure("s", "s", ParameterType.STRING, null, "s", null, null, null),
                new ModelMeasure("p", "p", ParameterType.GEOSPATIAL, null, "lat", "lon", null, null),
                numeric("absent", "nope"));
        SensorReading reading = VendorPayloadParser.readings(settings(null, null, null, null), measures, "bat", List.of(doc)).get(0);
        assertThat((BigDecimal) reading.values().get("t")).isEqualByComparingTo("3.12");
        assertThat((BigDecimal) reading.values().get("h")).isEqualByComparingTo("55.5");
        assertThat((BigDecimal) reading.values().get("door")).isEqualByComparingTo("1");
        assertThat(reading.values()).containsEntry("s", "ok").doesNotContainKey("absent");
        assertThat(reading.values().get("p")).isEqualTo(Map.of("lat", new BigDecimal("3.86"), "lng", new BigDecimal("11.52")));
        assertThat(reading.battery()).isEqualTo(87);
        assertThat(reading.timestamp()).isNull();
    }

    @Test
    void understandsUsualDates() {
        Instant expected = Instant.parse("2026-12-26T09:00:00Z");
        for (Object raw : new Object[] {"2026-12-26T09:00:00Z", "2026-12-26T10:00:00+01:00", 1798275600, 1798275600000L,
                "1798275600", 1.7982756E9, "Sat, 26 Dec 2026 09:00:00 GMT"}) {
            assertThat(VendorPayloadParser.timestamp(raw, "Africa/Douala")).as("%s", raw).isEqualTo(expected);
        }
        for (String raw : new String[] {"2026-12-26 10:00:00", "2026-12-26T10:00", "26/12/2026 10:00"}) {
            assertThat(VendorPayloadParser.timestamp(raw, "Africa/Douala")).as(raw).isEqualTo(expected);
        }
        assertThat(VendorPayloadParser.timestamp("hier", null)).isNull();
    }

    @Test
    void sortsHistoryAndSeparatesSensors() throws Exception {
        Object doc = json("{`items`:[{`mac`:`AA`,`at`:200000000,`t`:2},{`mac`:`BB`,`at`:100000000,`t`:9},{`mac`:`AA`,`at`:100000000,`t`:1}]}");
        ConnectorSettings settings = settings("items", "mac", "at", null);
        List<SensorReading> readings = VendorPayloadParser.readings(settings, List.of(numeric("t", "t")), null,
                VendorPayloadParser.recordsOf(settings, doc, "aa"));
        assertThat(readings).extracting(r -> r.values().get("t").toString()).containsExactly("1", "2");
    }

    @Test
    void findsRecordsIndexedBySensorIdentifier() throws Exception {
        Object doc = json("{`data`:{`s.1`:{`last`:{`t`:5}},`s2`:{`last`:{`t`:6}}}}");
        assertThat(VendorPayloadParser.recordsOf(settings("data.{id}.last", null, null, null), doc, "s.1"))
                .isEqualTo(List.of(Map.of("t", 5)));
    }
}
