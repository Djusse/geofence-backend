package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SubscriptionServiceTest {

    @Test
    void shouldSubscribeIndividualUser() {
        SubscriptionPersistencePort subPersistence = mock(SubscriptionPersistencePort.class);
        UserPersistencePort userPersistence = mock(UserPersistencePort.class);

        UUID userId = UUID.randomUUID();
        UserAccount user = UserAccount.restoreAccount(
                userId, "First", "Last", "email@test.com", "user", "pwd",
                UserRole.INDIVIDUAL, true, false, Instant.now(), Instant.now()
        );

        when(userPersistence.findById(userId)).thenReturn(Optional.of(user));
        when(subPersistence.findActiveByUserId(userId)).thenReturn(Optional.empty());
        when(subPersistence.save(any(Subscription.class))).thenAnswer(invocation -> invocation.getArgument(0));

        com.yowyob.geofence.domain.port.out.KernelSubscriptionPort kernelSubPort = mock(com.yowyob.geofence.domain.port.out.KernelSubscriptionPort.class);
        when(kernelSubPort.getSubscription(any(UUID.class), any())).thenReturn(Optional.empty());
        SubscriptionService service = new SubscriptionService(subPersistence, userPersistence, kernelSubPort);
        Subscription result = service.subscribeIndividual(
                userId, "Premium Plan", BigDecimal.TEN, Instant.now().plus(Duration.ofDays(30)), 15, null
        );

        assertThat(result).isInstanceOf(IndividualSubscription.class);
        assertThat(result.userId()).isEqualTo(userId);
        assertThat(result.name()).isEqualTo("Premium Plan");
        assertThat(result.pricePerMonth()).isEqualTo(BigDecimal.TEN);
        assertThat(((IndividualSubscription) result).maxObjects()).isEqualTo(15);
    }

    @Test
    void shouldDeactivateOldSubscriptionOnNewSubscription() {
        SubscriptionPersistencePort subPersistence = mock(SubscriptionPersistencePort.class);
        UserPersistencePort userPersistence = mock(UserPersistencePort.class);

        UUID userId = UUID.randomUUID();
        UserAccount user = UserAccount.restoreAccount(
                userId, "First", "Last", "email@test.com", "user", "pwd",
                UserRole.DEVELOPER, true, false, Instant.now(), Instant.now()
        );

        DeveloperSubscription oldSub = new DeveloperSubscription(
                UUID.randomUUID(), userId, "Old Plan", BigDecimal.ZERO, true,
                Instant.now().plus(Duration.ofDays(10)), Instant.now(), Instant.now(), 1, 5
        );

        when(userPersistence.findById(userId)).thenReturn(Optional.of(user));
        when(subPersistence.findActiveByUserId(userId)).thenReturn(Optional.of(oldSub));
        when(subPersistence.save(any(Subscription.class))).thenAnswer(invocation -> invocation.getArgument(0));

        com.yowyob.geofence.domain.port.out.KernelSubscriptionPort kernelSubPort = mock(com.yowyob.geofence.domain.port.out.KernelSubscriptionPort.class);
        when(kernelSubPort.getSubscription(any(UUID.class), any())).thenReturn(Optional.empty());
        SubscriptionService service = new SubscriptionService(subPersistence, userPersistence, kernelSubPort);
        service.subscribeDeveloper(
                userId, "New Plan", BigDecimal.TEN, Instant.now().plus(Duration.ofDays(30)), 3, 20
        );

        assertThat(oldSub.isActive()).isFalse();
        verify(subPersistence).save(oldSub);
    }

    @Test
    void shouldThrowUserNotFoundWhenUserIdInvalid() {
        SubscriptionPersistencePort subPersistence = mock(SubscriptionPersistencePort.class);
        UserPersistencePort userPersistence = mock(UserPersistencePort.class);

        UUID userId = UUID.randomUUID();
        when(userPersistence.findById(userId)).thenReturn(Optional.empty());

        com.yowyob.geofence.domain.port.out.KernelSubscriptionPort kernelSubPort = mock(com.yowyob.geofence.domain.port.out.KernelSubscriptionPort.class);
        when(kernelSubPort.getSubscription(any(UUID.class), any())).thenReturn(Optional.empty());
        SubscriptionService service = new SubscriptionService(subPersistence, userPersistence, kernelSubPort);

        assertThatThrownBy(() -> service.getActiveSubscription(userId))
                .isInstanceOf(UserNotFoundException.class);
    }
}
