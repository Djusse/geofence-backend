package com.yowyob.geofence.config;

import org.junit.jupiter.api.Test;
import org.springframework.boot.env.YamlPropertySourceLoader;
import org.springframework.core.env.MapPropertySource;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.core.io.FileSystemResource;

import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

/** The pairing QR code must carry an address the phone can reach, with no extra variable to set on the server. */
class PublicUrlConfigurationTest {

    private static final UUID OBJECT_ID = UUID.randomUUID();

    @Test
    void followsThePublicUrlOfTheServer() throws Exception {
        Urls urls = urls(Map.of("GEOFENCE_PUBLIC_BASE_URL", "http://13.49.68.169"));

        assertThat(urls.config()).isEqualTo("http://13.49.68.169/v1/config-mobile/abc");
        assertThat(urls.ingestion()).isEqualTo("http://13.49.68.169/v1/mesures/" + OBJECT_ID + "?apiKey=k");
    }

    @Test
    void dedicatedVariablesWin() throws Exception {
        Urls urls = urls(Map.of(
                "GEOFENCE_PUBLIC_BASE_URL", "https://www.test",
                "GEOFENCE_MOBILE_CONFIG_PUBLIC_BASE_URL", "https://api.test",
                "GEOFENCE_INGESTION_BASE_URL", "https://in.test/v1/mesures"));

        assertThat(urls.config()).startsWith("https://api.test/v1/config-mobile/");
        assertThat(urls.ingestion()).startsWith("https://in.test/v1/mesures/");
    }

    @Test
    void usesLocalhostOnADevelopmentMachine() throws Exception {
        Urls urls = urls(Map.of("GEOFENCE_PUBLIC_BASE_URL", ""));

        assertThat(urls.config()).startsWith("http://localhost:8080/v1/config-mobile/");
        assertThat(urls.ingestion()).startsWith("http://localhost:8080/v1/mesures/");
    }

    private record Urls(String config, String ingestion) {}

    private static Urls urls(Map<String, Object> variables) throws Exception {
        StandardEnvironment environment = new StandardEnvironment();
        environment.getPropertySources().addFirst(new MapPropertySource("variables", variables));
        new YamlPropertySourceLoader().load("application", new FileSystemResource("src/main/resources/application.yaml"))
                .forEach(environment.getPropertySources()::addLast);
        MobileConfigProperties mobile = new MobileConfigProperties();
        mobile.setPublicBaseUrl(environment.getProperty("geofence.mobile-config.public-base-url"));
        IngestionProperties ingestion = new IngestionProperties();
        ingestion.setBaseUrl(environment.getProperty("geofence.ingestion.base-url"));
        return new Urls(mobile.buildConfigUrl("abc"), ingestion.buildDeviceIngestionUrl(OBJECT_ID, "k"));
    }
}
