package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.KernelSubscription;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.SubscribeUserUseCase;
import com.yowyob.geofence.domain.port.out.KernelSubscriptionPort;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service implementing subscription use cases.
 *
 * <p>Integrates best-effort subscription synchronization with the Kernel,
 * dynamically updating local resource limits (max devices, max parameters)
 * while maintaining complete offline independence.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Service
@Transactional
public class SubscriptionService implements GetActiveSubscriptionUseCase, SubscribeUserUseCase {

    private static final Logger log = LoggerFactory.getLogger(SubscriptionService.class);

    private final SubscriptionPersistencePort persistencePort;
    private final UserPersistencePort userPersistencePort;
    private final KernelSubscriptionPort kernelSubscriptionPort;

    public SubscriptionService(
            SubscriptionPersistencePort persistencePort,
            UserPersistencePort userPersistencePort,
            KernelSubscriptionPort kernelSubscriptionPort
    ) {
        this.persistencePort = persistencePort;
        this.userPersistencePort = userPersistencePort;
        this.kernelSubscriptionPort = kernelSubscriptionPort;
    }

    @Override
    public Optional<Subscription> getActiveSubscription(UUID userId) {
        return getActiveSubscription(userId, null);
    }

    /**
     * Retrieves the active subscription for a user, optionally synchronizing
     * limits and status from the Kernel.
     *
     * @param userId    the local user identifier
     * @param userToken the HTTP request Bearer token to authorize Kernel API calls
     * @return the active subscription
     */
    public Optional<Subscription> getActiveSubscription(UUID userId, String userToken) {
        // First verify user exists
        userPersistencePort.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + userId));

        Optional<Subscription> activeOpt = persistencePort.findActiveByUserId(userId);
        if (activeOpt.isPresent()) {
            Subscription subscription = activeOpt.get();
            if (subscription.isExpired()) {
                subscription.deactivate();
                persistencePort.save(subscription);
                return Optional.empty();
            }

            // Sync quotas with the Kernel in best-effort mode
            try {
                syncSubscriptionWithKernel(subscription, userToken);
            } catch (Exception e) {
                log.warn("Best-effort Kernel subscription sync skipped for userId={}: {}", userId, e.getMessage());
            }

            return Optional.of(subscription);
        }
        return Optional.empty();
    }

    private void syncSubscriptionWithKernel(Subscription localSub, String userToken) {
        Optional<KernelSubscription> kernelSubOpt = kernelSubscriptionPort.getSubscription(localSub.userId(), userToken);
        if (kernelSubOpt.isPresent()) {
            KernelSubscription kernelSub = kernelSubOpt.get();
            if (kernelSub.isActive()) {
                log.info("Synchronizing subscription limits with Kernel for userId={}", localSub.userId());
                
                // Align expiry dates
                if (kernelSub.expiresAt() != null) {
                    localSub.updateExpirationDate(kernelSub.expiresAt());
                }

                // Align plan name/code
                if (kernelSub.planCode() != null && !kernelSub.planCode().equalsIgnoreCase(localSub.name())) {
                    localSub.updateDetails(kernelSub.planCode(), localSub.price());
                }

                // Align specific subscription type limits
                if (localSub instanceof IndividualSubscription indSub) {
                    indSub.updateLimits(
                            kernelSub.maxObjects() > 0 ? kernelSub.maxObjects() : indSub.maxObjects(),
                            kernelSub.maxParameters() > 0 ? kernelSub.maxParameters() : indSub.maxParametersPerObject()
                    );
                } else if (localSub instanceof DeveloperSubscription devSub) {
                    devSub.updateLimits(
                            kernelSub.maxObjects() > 0 ? kernelSub.maxObjects() : devSub.maxObjectsPerPlatform(),
                            kernelSub.maxParameters() > 0 ? kernelSub.maxParameters() : devSub.maxParametersPerObject()
                    );
                }
                
                persistencePort.save(localSub);
            }
        }
    }


    @Override
    public Subscription subscribeIndividual(
            UUID userId,
            String name,
            BigDecimal price,
            String currency,
            Instant expirationDate,
            Integer maxObjects,
            Integer maxParametersPerObject
    ) {
        UserAccount user = userPersistencePort.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + userId));

        if (user.role() == UserRole.SUPER_ADMIN) {
            throw new IllegalArgumentException("Super administrators cannot have subscriptions");
        }
        if (user.role() != UserRole.INDIVIDUAL) {
            throw new IllegalArgumentException("User role does not support individual subscriptions: " + user.role());
        }

        persistencePort.findActiveByUserId(userId).ifPresent(sub -> {
            sub.deactivate();
            persistencePort.save(sub);
        });

        Instant now = Instant.now();
        IndividualSubscription newSub = new IndividualSubscription(
                UUID.randomUUID(),
                userId,
                name,
                price,
                true,
                expirationDate,
                now,
                now,
                maxObjects,
                maxParametersPerObject
        );
        newSub.updateCurrency(currency);
        return persistencePort.save(newSub);
    }

    @Override
    public Subscription subscribeDeveloper(
            UUID userId,
            String name,
            BigDecimal price,
            String currency,
            Instant expirationDate,
            Integer maxObjectsPerPlatform,
            Integer maxParametersPerObject
    ) {
        UserAccount user = userPersistencePort.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + userId));

        if (user.role() == UserRole.SUPER_ADMIN) {
            throw new IllegalArgumentException("Super administrators cannot have subscriptions");
        }
        if (user.role() != UserRole.DEVELOPER) {
            throw new IllegalArgumentException("User role does not support developer subscriptions: " + user.role());
        }

        persistencePort.findActiveByUserId(userId).ifPresent(sub -> {
            sub.deactivate();
            persistencePort.save(sub);
        });

        Instant now = Instant.now();
        DeveloperSubscription newSub = new DeveloperSubscription(
                UUID.randomUUID(),
                userId,
                name,
                price,
                true,
                expirationDate,
                now,
                now,
                maxObjectsPerPlatform,
                maxParametersPerObject
        );
        newSub.updateCurrency(currency);
        return persistencePort.save(newSub);
    }
}
