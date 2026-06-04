package com.yowyob.geofence.infrastructure.adapter.out.notification;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.domain.port.out.WebhookDispatchPort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * Delivers an alert to a platform webhook over HTTP. The JSON body is signed with an
 * HMAC-SHA256 signature (header {@code X-Geofence-Signature}) when the webhook declares
 * a secret. Delivery is retried with a short backoff up to {@code maxAttempts}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class WebhookDispatchAdapter implements WebhookDispatchPort {

    private static final Logger LOG = LoggerFactory.getLogger(WebhookDispatchAdapter.class);
    private static final String HMAC_ALGO = "HmacSHA256";

    private final ObjectMapper objectMapper = new ObjectMapper().findAndRegisterModules();
    private final HttpClient httpClient;

    public WebhookDispatchAdapter() {
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(3))
                .build();
    }

    @Override
    public boolean deliver(Webhook webhook, Alert alert, int maxAttempts) {
        if (webhook == null || webhook.url() == null) {
            return false;
        }
        String body;
        try {
            body = objectMapper.writeValueAsString(payload(alert));
        } catch (Exception e) {
            LOG.error("Failed to serialize webhook payload for alert {}", alert.id(), e);
            return false;
        }

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                HttpRequest.Builder builder = HttpRequest.newBuilder()
                        .uri(URI.create(webhook.url()))
                        .timeout(Duration.ofSeconds(5))
                        .header("Content-Type", "application/json")
                        .header("X-Geofence-Event", "alert.raised")
                        .header("X-Geofence-Alert-Id", alert.id().toString());
                if (webhook.secret() != null && !webhook.secret().isBlank()) {
                    builder.header("X-Geofence-Signature", "sha256=" + sign(body, webhook.secret()));
                }
                HttpRequest request = builder
                        .POST(HttpRequest.BodyPublishers.ofString(body, StandardCharsets.UTF_8))
                        .build();
                HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
                if (response.statusCode() >= 200 && response.statusCode() < 300) {
                    return true;
                }
                LOG.warn("Webhook attempt {}/{} for alert {} returned HTTP {}",
                        attempt, maxAttempts, alert.id(), response.statusCode());
            } catch (Exception e) {
                LOG.warn("Webhook attempt {}/{} for alert {} failed: {}",
                        attempt, maxAttempts, alert.id(), e.getMessage());
            }
            sleepBackoff(attempt);
        }
        return false;
    }

    private Map<String, Object> payload(Alert alert) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("alertId", alert.id());
        map.put("objectId", alert.objectId());
        map.put("externalIdentifier", alert.externalIdentifier());
        map.put("platformId", alert.platformId());
        map.put("parameterId", alert.parameterId());
        map.put("parameterName", alert.parameterName());
        map.put("parameterType", alert.parameterType());
        map.put("ruleType", alert.ruleType());
        map.put("severity", alert.severity());
        map.put("triggeringValue", alert.triggeringValue());
        map.put("message", alert.message());
        map.put("createdAt", alert.createdAt());
        return map;
    }

    private String sign(String body, String secret) throws Exception {
        Mac mac = Mac.getInstance(HMAC_ALGO);
        mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_ALGO));
        byte[] digest = mac.doFinal(body.getBytes(StandardCharsets.UTF_8));
        StringBuilder hex = new StringBuilder(digest.length * 2);
        for (byte b : digest) {
            hex.append(String.format("%02x", b));
        }
        return hex.toString();
    }

    private void sleepBackoff(int attempt) {
        try {
            Thread.sleep(Math.min(500L * attempt, 2000L));
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
