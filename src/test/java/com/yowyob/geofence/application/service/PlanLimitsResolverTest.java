package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.LimitesPlanV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PlanAbonnementV1;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class PlanLimitsResolverTest {

    private final UUID userId = UUID.randomUUID();
    private final Instant now = Instant.now();
    private V1PlansCatalog catalog;
    private UserPersistencePort users;
    private PlanLimitsResolver resolver;

    @BeforeEach
    void setUp() {
        catalog = mock(V1PlansCatalog.class);
        users = mock(UserPersistencePort.class);
        resolver = new PlanLimitsResolver(catalog, users);
        PlanAbonnementV1 unlimited = new PlanAbonnementV1(
                "plan-test", "plan test", "", BigDecimal.ZERO, "EUR", "mensuel", "plateforme",
                new LimitesPlanV1(-1, -1, -1, -1, -1, -1), List.of(), true, false, now, now
        );
        when(catalog.findForSubscription("plan test", "plateforme")).thenReturn(Optional.of(unlimited));
    }

    @Test
    void platformAccountStillHoldingAnIndividualSubscriptionGetsItsPlanLimits() {
        role(UserRole.DEVELOPER);
        Subscription subscription = individual("plan test");

        assertThat(resolver.maxParameters(subscription)).isEqualTo(-1);
        assertThat(resolver.maxObjects(subscription)).isEqualTo(-1);
    }

    @Test
    void individualAccountDoesNotGetPlatformLimits() {
        role(UserRole.INDIVIDUAL);

        assertThat(resolver.maxParameters(individual("plan test"))).isEqualTo(3);
    }

    @Test
    void subscriptionLimitsApplyWhenThePlanNoLongerExists() {
        role(UserRole.DEVELOPER);
        Subscription subscription = new DeveloperSubscription(
                UUID.randomUUID(), userId, "ancien plan", BigDecimal.ZERO, true, null, now, now, 5, 3
        );

        assertThat(resolver.maxParameters(subscription)).isEqualTo(3);
    }

    private Subscription individual(String plan) {
        return new IndividualSubscription(
                UUID.randomUUID(), userId, plan, BigDecimal.ZERO, true, null, now, now, 5, 3
        );
    }

    private void role(UserRole role) {
        UserAccount user = mock(UserAccount.class);
        when(user.role()).thenReturn(role);
        when(users.findById(userId)).thenReturn(Optional.of(user));
    }
}
