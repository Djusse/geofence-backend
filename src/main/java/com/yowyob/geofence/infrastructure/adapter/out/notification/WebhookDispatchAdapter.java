package com.yowyob.geofence.infrastructure.adapter.out.notification;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.domain.model.WebhookDelivery;
import com.yowyob.geofence.domain.port.out.WebhookDeliveryPersistencePort;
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
    private final WebhookDeliveryPersistencePort webhook_delivery_persistence_port;

    private final UserPersistencePort users;

    public WebhookDispatchAdapter(WebhookDeliveryPersistencePort webhook_delivery_persistence_port,
                                  UserPersistencePort users) {
        this.users = users;
        this.webhook_delivery_persistence_port = webhook_delivery_persistence_port;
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
            recordDelivery(alert, "echec", null, 1, maxAttempts, e.getMessage());
            return false;
        }

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            Integer http_code = null;
            String error_message = null;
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
                http_code = response.statusCode();
                if (http_code >= 200 && http_code < 300) {
                    recordDelivery(alert, "succes", http_code, attempt, maxAttempts, null);
                    return true;
                }
                error_message = "HTTP " + http_code;
                LOG.warn("Webhook attempt {}/{} for alert {} returned HTTP {}",
                        attempt, maxAttempts, alert.id(), http_code);
            } catch (Exception e) {
                error_message = e.getMessage();
                LOG.warn("Webhook attempt {}/{} for alert {} failed: {}",
                        attempt, maxAttempts, alert.id(), e.getMessage());
            }
            String statut = attempt < maxAttempts ? "retry" : "echec";
            recordDelivery(alert, statut, http_code, attempt, maxAttempts, error_message);
            sleepBackoff(attempt);
        }
        return false;
    }

    private void recordDelivery(
            Alert alert,
            String statut,
            Integer http_code,
            int attempt,
            int max_attempts,
            String error_message
    ) {
        if (alert.platformId() == null) {
            return;
        }
        webhook_delivery_persistence_port.save(WebhookDelivery.recordAttempt(
                alert.platformId(),
                alert.id(),
                statut,
                http_code,
                attempt,
                max_attempts,
                error_message,
                "alerte"
        ));
    }

    private Map<String, Object> payload(Alert alert) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("alertId", alert.id());
        map.put("objetId", alert.objectId());
        map.put("identifiantUtilisateur", alert.externalUserId());
        map.put("parametre", alert.parameterName());
        map.put("typeRegle", alert.ruleType() != null ? alert.ruleType().name() : null);
        map.put("severite", alert.severity() != null
                ? com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper.toSeveriteV1(alert.severity())
                : "critique");
        // Dans la langue du compte propriétaire de la plateforme.
        map.put("message", Messages.translate(alert.message(), users.findById(alert.ownerUserId())
                .map(user -> Messages.fromTag(user.getLocale()))
                .orElse(Messages.Lang.FR)));
        map.put("valeurDeclenchante", alert.triggeringValue());
        // P8 fix : ISO 8601 au lieu de secondes Unix décimales
        map.put("createdAt", alert.createdAt() != null ? alert.createdAt().toString() : null);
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
