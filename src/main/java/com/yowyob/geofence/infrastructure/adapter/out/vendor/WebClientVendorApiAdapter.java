package com.yowyob.geofence.infrastructure.adapter.out.vendor;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.application.service.devicemanager.DeviceManagerProperties;
import com.yowyob.geofence.application.service.devicemanager.JsonPathReader;
import com.yowyob.geofence.domain.exception.VendorApiException;
import com.yowyob.geofence.domain.exception.VendorApiException.Kind;
import com.yowyob.geofence.domain.model.devicemanager.ConnectorAuth;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.model.devicemanager.VendorResponse;
import com.yowyob.geofence.domain.port.out.VendorApiPort;
import io.netty.channel.ChannelOption;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.BodyInserters;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.net.InetAddress;
import java.net.URI;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Generic client for manufacturers' REST APIs. Bounded in time and size, never follows
 * redirects and refuses internal addresses, since the URL comes from a form.
 */
@Component
public class WebClientVendorApiAdapter implements VendorApiPort {

    private static final Duration TIMEOUT = Duration.ofSeconds(15);
    private static final Duration TOKEN_LIFETIME = Duration.ofMinutes(10);
    private static final int MAX_BYTES = 2 * 1024 * 1024;

    private final DeviceManagerProperties properties;
    private final ObjectMapper json = new ObjectMapper();
    private final Map<AccountKey, Token> tokens = new ConcurrentHashMap<>();
    private final WebClient client = WebClient.builder()
            .clientConnector(new ReactorClientHttpConnector(
                    HttpClient.create().option(ChannelOption.CONNECT_TIMEOUT_MILLIS, 5000)))
            .codecs(codecs -> codecs.defaultCodecs().maxInMemorySize(MAX_BYTES))
            .defaultHeader(HttpHeaders.USER_AGENT, "device-connector")
            .build();

    public WebClientVendorApiAdapter(DeviceManagerProperties properties) {
        this.properties = properties;
    }

    @Override
    public VendorResponse get(DeviceConnector connector, String path, String externalId, Instant since) {
        long started = System.nanoTime();
        String base = connector.baseUrl() == null ? "" : connector.baseUrl().trim();
        String resolved = resolve(path, externalId, since);
        if (base.startsWith(DemoVendorApi.SCHEME)) {
            return new VendorResponse(200, DemoVendorApi.get(resolved, Instant.now()), elapsed(started));
        }
        ConnectorAuth auth = connector.auth();
        if (auth == null) {
            throw new VendorApiException(Kind.CONFIGURATION,
                    "Les identifiants du fabricant ne sont plus lisibles. Ressaisissez-les dans le connecteur.");
        }
        String url = base.replaceAll("/+$", "") + resolved;
        boolean session = auth.type() == ConnectorAuth.Type.LOGIN || auth.type() == ConnectorAuth.Type.OAUTH2;
        Answer answer = call(url, auth, session ? token(base, auth, false) : null);
        if (session && answer.status() == 401) {
            answer = call(url, auth, token(base, auth, true));
        }
        return new VendorResponse(answer.status(), decode(requireSuccess(answer)), elapsed(started));
    }

    private Answer call(String url, ConnectorAuth auth, String token) {
        String target = url;
        if (auth.type() == ConnectorAuth.Type.QUERY_KEY) {
            target += (url.contains("?") ? "&" : "?") + encode(auth.name()) + "=" + encode(auth.secret());
        }
        WebClient.RequestHeadersSpec<?> request = client.get().uri(checked(target))
                .accept(MediaType.APPLICATION_JSON, MediaType.ALL);
        switch (auth.type()) {
            case HEADER_KEY -> request.header(auth.name(), auth.secret());
            case BEARER -> request.header(HttpHeaders.AUTHORIZATION, "Bearer " + auth.secret());
            case BASIC -> request.headers(h -> h.setBasicAuth(auth.name(), auth.secret(), StandardCharsets.UTF_8));
            case LOGIN, OAUTH2 -> {
                boolean standard = auth.tokenHeader() == null || auth.tokenHeader().isBlank()
                        || HttpHeaders.AUTHORIZATION.equalsIgnoreCase(auth.tokenHeader());
                request.header(standard ? HttpHeaders.AUTHORIZATION : auth.tokenHeader(),
                        standard ? "Bearer " + token : token);
            }
            default -> {
                // No credentials, or already in the URL.
            }
        }
        return exchange(request);
    }

    private String token(String base, ConnectorAuth auth, boolean renew) {
        AccountKey key = new AccountKey(base, auth);
        Token known = tokens.get(key);
        if (!renew && known != null && known.expires().isAfter(Instant.now())) {
            return known.value();
        }
        String login = auth.loginPath().trim();
        String url = login.startsWith("http://") || login.startsWith("https://")
                ? login
                : base.replaceAll("/+$", "") + (login.startsWith("/") ? login : "/" + login);
        WebClient.RequestBodySpec request = client.post().uri(checked(url)).accept(MediaType.APPLICATION_JSON);
        WebClient.RequestHeadersSpec<?> ready;
        if (auth.type() == ConnectorAuth.Type.OAUTH2) {
            ready = request.contentType(MediaType.APPLICATION_FORM_URLENCODED)
                    .body(BodyInserters.fromFormData("grant_type", "client_credentials")
                            .with("client_id", auth.name()).with("client_secret", auth.secret()));
        } else {
            Map<String, String> body = new LinkedHashMap<>();
            body.put(orDefault(auth.loginUserField(), "username"), auth.name());
            body.put(orDefault(auth.loginSecretField(), "password"), auth.secret());
            try {
                ready = request.contentType(MediaType.APPLICATION_JSON).bodyValue(json.writeValueAsString(body));
            } catch (JsonProcessingException e) {
                throw new IllegalStateException(e);
            }
        }
        Object value = JsonPathReader.read(decode(requireSuccess(exchange(ready))),
                orDefault(auth.tokenPath(), auth.type() == ConnectorAuth.Type.OAUTH2 ? "access_token" : "token"));
        if (value == null || value instanceof Map || value instanceof Iterable) {
            throw new VendorApiException(Kind.AUTH,
                    "Connexion acceptée, mais aucun jeton trouvé dans la réponse. Vérifiez le chemin du jeton.");
        }
        tokens.values().removeIf(token -> token.expires().isBefore(Instant.now()));
        tokens.put(key, new Token(String.valueOf(value), Instant.now().plus(TOKEN_LIFETIME)));
        return String.valueOf(value);
    }

    private Answer exchange(WebClient.RequestHeadersSpec<?> request) {
        try {
            return request.exchangeToMono(response -> response.bodyToMono(String.class).defaultIfEmpty("")
                            .map(body -> new Answer(response.statusCode().value(), body)))
                    .block(TIMEOUT);
        } catch (RuntimeException e) {
            if (e.getCause() instanceof org.springframework.core.io.buffer.DataBufferLimitException
                    || e instanceof org.springframework.core.io.buffer.DataBufferLimitException) {
                throw new VendorApiException(Kind.FORMAT, "La réponse du fabricant est trop volumineuse (2 Mo maximum).");
            }
            throw new VendorApiException(Kind.NETWORK,
                    "L'API du fabricant ne répond pas. Vérifiez son adresse ou réessayez plus tard.");
        }
    }

    private static String requireSuccess(Answer answer) {
        int status = answer.status();
        if (status >= 200 && status < 300) {
            return answer.body();
        }
        if (status == 401 || status == 403) {
            throw new VendorApiException(Kind.AUTH, "Le fabricant refuse les identifiants (" + status + ").");
        }
        if (status == 404) {
            throw new VendorApiException(Kind.NOT_FOUND,
                    "L'API du fabricant ne connaît pas cette adresse ou ce capteur (404).");
        }
        if (status == 429) {
            throw new VendorApiException(Kind.RATE_LIMIT, "Le fabricant limite le nombre d'appels (429).");
        }
        throw new VendorApiException(Kind.HTTP, "L'API du fabricant a répondu avec une erreur (" + status + ").");
    }

    private Object decode(String body) {
        try {
            Object value = json.readValue(body, Object.class);
            if (value != null) {
                return value;
            }
        } catch (JsonProcessingException e) {
            // Reported below.
        }
        throw new VendorApiException(Kind.FORMAT, "La réponse du fabricant n'est pas du JSON.");
    }

    private static String resolve(String path, String externalId, Instant since) {
        Instant from = since == null ? Instant.now().minus(Duration.ofHours(1)) : since;
        String resolved = path == null ? "" : path.trim()
                .replace("{id}", externalId == null ? "" : encode(externalId))
                .replace("{depuis_ms}", String.valueOf(from.toEpochMilli()))
                .replace("{depuis}", encode(from.toString()));
        return resolved.isEmpty() || resolved.startsWith("/") || resolved.startsWith("?") ? resolved : "/" + resolved;
    }

    private URI checked(String url) {
        URI uri;
        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new VendorApiException(Kind.CONFIGURATION, "L'adresse de l'API n'est pas valide.");
        }
        if (uri.getHost() == null || !("https".equals(uri.getScheme()) || "http".equals(uri.getScheme()))) {
            throw new VendorApiException(Kind.CONFIGURATION, "L'adresse de l'API n'est pas valide.");
        }
        if (!properties.allowPrivateNetworks()) {
            try {
                for (InetAddress address : InetAddress.getAllByName(uri.getHost())) {
                    if (isInternal(address)) {
                        throw new VendorApiException(Kind.CONFIGURATION,
                                "Cette adresse désigne un réseau interne : elle n'est pas autorisée.");
                    }
                }
            } catch (UnknownHostException e) {
                throw new VendorApiException(Kind.NETWORK,
                        "L'API du fabricant ne répond pas. Vérifiez son adresse ou réessayez plus tard.");
            }
        }
        return uri;
    }

    static boolean isInternal(InetAddress address) {
        byte[] bytes = address.getAddress();
        boolean carrier_grade_nat = bytes.length == 4 && (bytes[0] & 0xff) == 100 && (bytes[1] & 0xc0) == 64;
        boolean unique_local_v6 = bytes.length == 16 && (bytes[0] & 0xfe) == 0xfc;
        return address.isAnyLocalAddress() || address.isLoopbackAddress() || address.isLinkLocalAddress()
                || address.isSiteLocalAddress() || address.isMulticastAddress() || carrier_grade_nat || unique_local_v6;
    }

    private static String encode(String value) {
        return URLEncoder.encode(value == null ? "" : value, StandardCharsets.UTF_8).replace("+", "%20");
    }

    private static String orDefault(String value, String fallback) {
        return value == null || value.isBlank() ? fallback : value;
    }

    private static long elapsed(long started) {
        return Duration.ofNanos(System.nanoTime() - started).toMillis();
    }

    private record Answer(int status, String body) {
    }

    private record Token(String value, Instant expires) {
    }

    /** Session tokens are shared by the calls that use the same account. */
    private record AccountKey(String base, ConnectorAuth auth) {
    }
}
