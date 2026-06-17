package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.SubscribeUserUseCase;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service implementing subscription use cases.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Service
@Transactional
public class SubscriptionService implements GetActiveSubscriptionUseCase, SubscribeUserUseCase {

    private final SubscriptionPersistencePort persistencePort;
    private final UserPersistencePort userPersistencePort;

    public SubscriptionService(SubscriptionPersistencePort persistencePort, UserPersistencePort userPersistencePort) {
        this.persistencePort = persistencePort;
        this.userPersistencePort = userPersistencePort;
    }

    @Override
    public Optional<Subscription> getActiveSubscription(UUID userId) {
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
            return Optional.of(subscription);
        }
        return Optional.empty();
    }

    @Override
    public Subscription subscribeIndividual(
            UUID userId,
            String name,
            BigDecimal price,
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
        return persistencePort.save(newSub);
    }

    @Override
    public Subscription subscribeDeveloper(
            UUID userId,
            String name,
            BigDecimal price,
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
        return persistencePort.save(newSub);
    }
}
