package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.SubscriptionNotFoundException;
import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.SubscribeUserUseCase;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.SubscribeUserRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.SubscriptionResponse;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * REST controller exposing subscription management endpoints.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@RestController
@RequestMapping("/api/users")
public class SubscriptionController {

    private final GetActiveSubscriptionUseCase getActiveSubscriptionUseCase;
    private final SubscribeUserUseCase subscribeUserUseCase;
    private final UserPersistencePort userPersistencePort;

    public SubscriptionController(
            GetActiveSubscriptionUseCase getActiveSubscriptionUseCase,
            SubscribeUserUseCase subscribeUserUseCase,
            UserPersistencePort userPersistencePort
    ) {
        this.getActiveSubscriptionUseCase = getActiveSubscriptionUseCase;
        this.subscribeUserUseCase = subscribeUserUseCase;
        this.userPersistencePort = userPersistencePort;
    }

    @GetMapping("/{user_id}/subscription")
    public Mono<ResponseEntity<SubscriptionResponse>> getActiveSubscription(@PathVariable("user_id") UUID userId) {
        Subscription subscription = getActiveSubscriptionUseCase.getActiveSubscription(userId)
                .orElseThrow(() -> new SubscriptionNotFoundException("No active subscription found for user: " + userId));
        return Mono.just(ResponseEntity.ok(SubscriptionResponse.fromDomain(subscription)));
    }

    @PostMapping("/{user_id}/subscription")
    public Mono<ResponseEntity<SubscriptionResponse>> subscribe(
            @PathVariable("user_id") UUID userId,
            @Valid @RequestBody SubscribeUserRequest request
    ) {
        UserAccount user = userPersistencePort.findById(userId)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + userId));

        int durationDays = request.durationDays() != null ? request.durationDays() : 30;
        Instant expirationDate = Instant.now().plus(java.time.Duration.ofDays(durationDays));
        BigDecimal price = request.pricePerMonth() != null ? request.pricePerMonth() : BigDecimal.ZERO;
        String name = request.name() != null ? request.name() : "Custom Subscription";

        Subscription subscription;
        if (user.role() == UserRole.INDIVIDUAL) {
            int maxObjects = request.maxObjects() != null ? request.maxObjects() : 5;
            int maxParametersPerObject = request.maxParametersPerObject() != null ? request.maxParametersPerObject() : 3;
            subscription = subscribeUserUseCase.subscribeIndividual(
                    userId,
                    name,
                    price,
                    expirationDate,
                    maxObjects,
                    maxParametersPerObject
            );
        } else if (user.role() == UserRole.DEVELOPER) {
            int maxObjectsPerPlatform = request.maxObjectsPerPlatform() != null ? request.maxObjectsPerPlatform() : 5;
            int maxParametersPerObject = request.maxParametersPerObject() != null ? request.maxParametersPerObject() : 3;
            subscription = subscribeUserUseCase.subscribeDeveloper(
                    userId,
                    name,
                    price,
                    expirationDate,
                    maxObjectsPerPlatform,
                    maxParametersPerObject
            );
        } else {
            throw new IllegalArgumentException("Super administrators cannot have subscriptions");
        }

        return Mono.just(ResponseEntity.ok(SubscriptionResponse.fromDomain(subscription)));
    }
}
