package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.PlatformAlreadyExistsException;
import com.yowyob.geofence.domain.exception.PlatformLimitExceededException;
import com.yowyob.geofence.domain.exception.PlatformNotFoundException;
import com.yowyob.geofence.domain.exception.SubscriptionNotFoundException;
import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformSummary;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.domain.model.WebhookPingResult;
import com.yowyob.geofence.domain.port.in.CreatePlatformUseCase;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.GetPlatformSummaryUseCase;
import com.yowyob.geofence.domain.port.in.GetPlatformUseCase;
import com.yowyob.geofence.domain.port.in.ManageWebhookUseCase;
import com.yowyob.geofence.domain.port.in.UpdatePlatformUseCase;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.security.SecureRandom;
import java.time.Instant;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service implementing the use cases for Platform and Webhook management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Service
public class PlatformService implements
        CreatePlatformUseCase,
        UpdatePlatformUseCase,
        GetPlatformUseCase,
        ManageWebhookUseCase,
        GetPlatformSummaryUseCase {

    private final PlatformPersistencePort platform_persistence_port;
    private final UserPersistencePort user_persistence_port;
    private final GetActiveSubscriptionUseCase get_active_subscription_use_case;
    private final WebClient web_client;
    private final SecureRandom secure_random = new SecureRandom();

    public PlatformService(
            PlatformPersistencePort platform_persistence_port,
            UserPersistencePort user_persistence_port,
            GetActiveSubscriptionUseCase get_active_subscription_use_case
    ) {
        this.platform_persistence_port = platform_persistence_port;
        this.user_persistence_port = user_persistence_port;
        this.get_active_subscription_use_case = get_active_subscription_use_case;
        this.web_client = WebClient.builder().build();
    }

    @Override
    public Platform createPlatform(UUID developer_id, String name, String description) {
        UserAccount user = user_persistence_port.findById(developer_id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + developer_id));

        if (user.role() != UserRole.DEVELOPER) {
            throw new IllegalArgumentException("Only developers can create platforms. User role: " + user.role());
        }

        Optional<Platform> existing = platform_persistence_port.findByDeveloperIdAndName(developer_id, name);
        if (existing.isPresent()) {
            throw new PlatformAlreadyExistsException("Platform name already exists for this developer: " + name);
        }

        Subscription active_sub = get_active_subscription_use_case.getActiveSubscription(developer_id)
                .orElseThrow(() -> new SubscriptionNotFoundException("No active subscription found for developer: " + developer_id));

        if (!active_sub.isActive()) {
            throw new SubscriptionNotFoundException("Active subscription is expired or inactive.");
        }

        int max_platforms = 1;
        if (active_sub instanceof DeveloperSubscription developer_sub) {
            max_platforms = developer_sub.maxPlatforms();
        }

        long current_count = platform_persistence_port.countByDeveloperId(developer_id);
        if (current_count >= max_platforms) {
            throw new PlatformLimitExceededException("Platform limit reached for current subscription (Limit: " + max_platforms + ")");
        }

        Platform platform = Platform.create(developer_id, name, description);
        return platform_persistence_port.save(platform);
    }

    @Override
    public Platform updatePlatform(UUID id, String description) {
        Platform platform = platform_persistence_port.findById(id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + id));
        platform.updateDetails(description);
        return platform_persistence_port.save(platform);
    }

    @Override
    public Platform deactivatePlatform(UUID id) {
        Platform platform = platform_persistence_port.findById(id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + id));
        platform.deactivate();
        return platform_persistence_port.save(platform);
    }

    @Override
    public Platform activatePlatform(UUID id) {
        Platform platform = platform_persistence_port.findById(id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + id));
        platform.activate();
        return platform_persistence_port.save(platform);
    }

    @Override
    public Optional<Platform> getPlatform(UUID id) {
        return platform_persistence_port.findById(id);
    }

    @Override
    public List<Platform> getPlatformsByDeveloper(UUID developer_id) {
        return platform_persistence_port.findAllByDeveloperId(developer_id);
    }

    @Override
    public List<Platform> getAllPlatforms() {
        return platform_persistence_port.findAll();
    }

    @Override
    public Platform configureWebhook(UUID platform_id, String url, String secret) {
        Platform platform = platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + platform_id));

        if (url == null || (!url.startsWith("http://") && !url.startsWith("https://"))) {
            throw new IllegalArgumentException("Invalid webhook URL. Must start with http:// or https://");
        }

        String webhook_secret = secret;
        if (webhook_secret == null || webhook_secret.trim().isEmpty()) {
            webhook_secret = generateSecureSecret();
        }

        Webhook webhook = new Webhook(url, webhook_secret, true, Instant.now());
        platform.configureWebhook(webhook);
        return platform_persistence_port.save(platform);
    }

    @Override
    public Platform toggleWebhook(UUID platform_id, boolean active) {
        Platform platform = platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + platform_id));

        Webhook current = platform.webhook();
        if (current == null) {
            throw new IllegalArgumentException("No webhook configured to toggle for platform: " + platform_id);
        }

        Webhook updated = new Webhook(current.url(), current.secret(), active, current.created_at(),
                current.nombreTentativesMax(), current.alerteEmailApresEchec());
        platform.configureWebhook(updated);
        return platform_persistence_port.save(platform);
    }

    @Override
    public Platform regenerateWebhookSecret(UUID platform_id) {
        Platform platform = platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + platform_id));

        Webhook current = platform.webhook();
        if (current == null) {
            throw new IllegalArgumentException("No webhook configured to regenerate secret for platform: " + platform_id);
        }

        Webhook updated = new Webhook(current.url(), generateSecureSecret(), current.isActive(), current.created_at(),
                current.nombreTentativesMax(), current.alerteEmailApresEchec());
        platform.configureWebhook(updated);
        return platform_persistence_port.save(platform);
    }

    @Override
    public Mono<WebhookPingResult> pingWebhook(UUID platform_id) {
        Platform platform = platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + platform_id));

        Webhook webhook = platform.webhook();
        if (webhook == null) {
            throw new IllegalArgumentException("No webhook configured for platform: " + platform_id);
        }

        Map<String, Object> payload = Map.of(
                "event", "ping",
                "timestamp", Instant.now().toString(),
                "message", "Geofence webhook test ping"
        );

        return web_client.post()
                .uri(webhook.url())
                .header("X-Geofence-Event", "ping")
                .header("X-Geofence-Secret", webhook.secret())
                .bodyValue(payload)
                .exchangeToMono(response -> {
                    int status = response.statusCode().value();
                    if (response.statusCode().is2xxSuccessful()) {
                        return Mono.just(new WebhookPingResult("SUCCESS", status, "Webhook pinged successfully."));
                    } else {
                        return Mono.just(new WebhookPingResult("FAILED", status, "Webhook returned non-2xx status code."));
                    }
                })
                .timeout(java.time.Duration.ofSeconds(5))
                .onErrorResume(ex -> Mono.just(new WebhookPingResult("FAILED", 500, "Connection failed: " + ex.getMessage())));
    }

    @Override
    public Platform updateWebhookSettings(UUID platform_id, Integer nombreTentativesMax, Boolean alerteEmailApresEchec) {
        Platform platform = platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + platform_id));

        Webhook current = platform.webhook();
        if (current == null) {
            throw new IllegalArgumentException("No webhook configured for platform: " + platform_id);
        }

        int effective_max = nombreTentativesMax != null ? nombreTentativesMax : current.nombreTentativesMax();
        boolean effective_email = alerteEmailApresEchec != null ? alerteEmailApresEchec : current.alerteEmailApresEchec();

        Webhook updated = new Webhook(current.url(), current.secret(), current.isActive(), current.created_at(),
                effective_max, effective_email);
        platform.configureWebhook(updated);
        return platform_persistence_port.save(platform);
    }

    @Override
    public PlatformSummary getPlatformSummary(UUID developer_id) {
        UserAccount user = user_persistence_port.findById(developer_id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + developer_id));

        if (user.role() != UserRole.DEVELOPER) {
            throw new IllegalArgumentException("Only developers can have platform statistics. User role: " + user.role());
        }

        Subscription active_sub = get_active_subscription_use_case.getActiveSubscription(developer_id)
                .orElseThrow(() -> new SubscriptionNotFoundException("No active subscription found for developer: " + developer_id));

        int max_platforms = 1;
        if (active_sub instanceof DeveloperSubscription developer_sub) {
            max_platforms = developer_sub.maxPlatforms();
        }

        long total = platform_persistence_port.countByDeveloperId(developer_id);
        long active = platform_persistence_port.countByDeveloperIdAndActive(developer_id, true);
        long inactive = platform_persistence_port.countByDeveloperIdAndActive(developer_id, false);
        long remaining = Math.max(0, max_platforms - total);

        return new PlatformSummary(total, active, inactive, max_platforms, remaining);
    }

    private String generateSecureSecret() {
        byte[] bytes = new byte[24];
        secure_random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }
}
