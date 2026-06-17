package com.yowyob.geofence.domain.model;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.Duration;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

class SubscriptionTest {

    @Test
    void shouldReportExpiredWhenExpirationDateIsPassed() {
        Instant past = Instant.now().minus(Duration.ofDays(1));
        IndividualSubscription sub = new IndividualSubscription(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Expired Plan",
                BigDecimal.ZERO,
                true,
                past,
                Instant.now(),
                Instant.now(),
                5,
                null
        );

        assertThat(sub.isExpired()).isTrue();
        assertThat(sub.isActive()).isFalse(); // Dynamic check
    }

    @Test
    void shouldReportNotExpiredWhenExpirationDateIsFuture() {
        Instant future = Instant.now().plus(Duration.ofDays(1));
        DeveloperSubscription sub = new DeveloperSubscription(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Active Plan",
                BigDecimal.TEN,
                true,
                future,
                Instant.now(),
                Instant.now(),
                3,
                10
        );

        assertThat(sub.isExpired()).isFalse();
        assertThat(sub.isActive()).isTrue();
    }

    @Test
    void shouldDeactivateSubscription() {
        Instant future = Instant.now().plus(Duration.ofDays(10));
        IndividualSubscription sub = new IndividualSubscription(
                UUID.randomUUID(),
                UUID.randomUUID(),
                "Active Plan",
                BigDecimal.ZERO,
                true,
                future,
                Instant.now(),
                Instant.now(),
                5,
                null
        );

        assertThat(sub.isActive()).isTrue();
        sub.deactivate();
        assertThat(sub.isActive()).isFalse();
    }
}
