package com.yowyob.geofence.infrastructure.adapter.out.vendor;

import com.sun.net.httpserver.HttpServer;
import com.yowyob.geofence.application.service.devicemanager.DeviceManagerProperties;
import com.yowyob.geofence.domain.exception.VendorApiException;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorAuth;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorAuth.Type;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.atomic.AtomicInteger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WebClientVendorApiAdapterTest {

    private HttpServer server;
    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final AtomicInteger logins = new AtomicInteger();
    private volatile String valid_token = "token-1";
    private final WebClientVendorApiAdapter adapter =
            new WebClientVendorApiAdapter(new DeviceManagerProperties(true, true, "k"));

    @BeforeEach
    void start() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().toString();
            String auth = exchange.getRequestHeaders().getFirst("Authorization");
            String body = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
            requests.add(path + " " + auth + " " + exchange.getRequestHeaders().getFirst("X-Key") + " " + body);
            int status = 200;
            String answer = "{\"ok\":true}";
            if (path.startsWith("/login")) {
                logins.incrementAndGet();
                answer = "{\"data\":{\"jwt\":\"" + valid_token + "\"}}";
            } else if (path.startsWith("/session") && !("Bearer " + valid_token).equals(auth)) {
                status = 401;
            } else if (path.startsWith("/html")) {
                answer = "<html>";
            } else if (path.startsWith("/redirect")) {
                status = 302;
                exchange.getResponseHeaders().add("Location", "/ok");
            } else if (path.startsWith("/big")) {
                answer = "\"" + "x".repeat(3 * 1024 * 1024) + "\"";
            }
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(status, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stop() {
        server.stop(0);
    }

    private DeviceConnector connector(ConnectorAuth auth) {
        return new DeviceConnector(UUID.randomUUID(), "x", DeviceConnector.Mode.PULL,
                "http://127.0.0.1:" + server.getAddress().getPort() + "/", null, auth, 60, true, "t",
                null, null, 0, null, null, null);
    }

    private static ConnectorAuth auth(Type type, String name, String secret) {
        return new ConnectorAuth(type, name, secret, null, null, null, null, null);
    }

    @Test
    void sendsEachKindOfCredentialsAndEncodesTheIdentifier() {
        adapter.get(connector(auth(Type.HEADER_KEY, "X-Key", "k1")), "/d/{id}", "a/b c", null);
        adapter.get(connector(auth(Type.QUERY_KEY, "key", "k&2")), "/d?x=1", null, null);
        adapter.get(connector(auth(Type.BEARER, null, "tok")), "d", null, null);
        adapter.get(connector(auth(Type.BASIC, "u", "p")), "/d", null, null);
        assertThat(requests.get(0)).startsWith("/d/a%2Fb%20c null k1");
        assertThat(requests.get(1)).startsWith("/d?x=1&key=k%262 ");
        assertThat(requests.get(2)).startsWith("/d Bearer tok");
        assertThat(requests.get(3)).startsWith("/d Basic dTpw");
    }

    @Test
    void logsInOnceThenRenewsAnExpiredSession() {
        DeviceConnector connector = connector(new ConnectorAuth(
                Type.LOGIN, "me", "pw", "/login", "email", null, "data.jwt", null));
        assertThat(adapter.get(connector, "/session", null, null).body()).isEqualTo(Map.of("ok", true));
        adapter.get(connector, "/session", null, null);
        assertThat(logins).hasValue(1);
        assertThat(requests.get(0)).contains("{\"email\":\"me\",\"password\":\"pw\"}");
        valid_token = "token-2";
        adapter.get(connector, "/session", null, null);
        assertThat(logins).hasValue(2);
    }

    @Test
    void explainsUnusableAnswers() {
        DeviceConnector connector = connector(ConnectorAuth.none());
        assertThatThrownBy(() -> adapter.get(connector, "/session", null, null)).hasMessageContaining("401");
        assertThatThrownBy(() -> adapter.get(connector, "/html", null, null)).hasMessageContaining("JSON");
        assertThatThrownBy(() -> adapter.get(connector, "/redirect", null, null)).hasMessageContaining("302");
        assertThatThrownBy(() -> adapter.get(connector, "/big", null, null)).hasMessageContaining("volumineuse");
        assertThat(requests).noneMatch(request -> request.startsWith("/ok"));
    }

    @Test
    void refusesInternalAddresses() throws Exception {
        WebClientVendorApiAdapter strict = new WebClientVendorApiAdapter(new DeviceManagerProperties(true, false, "k"));
        assertThatThrownBy(() -> strict.get(connector(ConnectorAuth.none()), "/d", null, null))
                .isInstanceOf(VendorApiException.class).hasMessageContaining("réseau interne");
        assertThat(requests).isEmpty();
        for (String ip : List.of("169.254.169.254", "10.0.0.1", "192.168.1.1", "100.64.0.1", "::1", "fd00::1", "0.0.0.0")) {
            assertThat(WebClientVendorApiAdapter.isInternal(InetAddress.getByName(ip))).as(ip).isTrue();
        }
        assertThat(WebClientVendorApiAdapter.isInternal(InetAddress.getByName("8.8.8.8"))).isFalse();
    }

    @Test
    void credentialsAreEncryptedAndTiedToTheKey() {
        SecretCipher cipher = new SecretCipher(new DeviceManagerProperties(true, false, "key-1"));
        String encrypted = cipher.encrypt("s3cret");
        assertThat(encrypted).doesNotContain("s3cret").isNotEqualTo(cipher.encrypt("s3cret"));
        assertThat(cipher.decrypt(encrypted)).isEqualTo("s3cret");
        assertThat(new SecretCipher(new DeviceManagerProperties(true, false, "key-2")).decrypt(encrypted)).isNull();
    }
}
