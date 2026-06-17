package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.SubscribeUserUseCase;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

/**
 * Web slice tests for {@link SubscriptionController}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@WebFluxTest(SubscriptionController.class)
@Import(GlobalExceptionHandler.class)
class SubscriptionControllerTest {

    @Autowired
    private WebTestClient webTestClient;

    @MockitoBean
    private GetActiveSubscriptionUseCase getActiveSubscriptionUseCase;

    @MockitoBean
    private SubscribeUserUseCase subscribeUserUseCase;

    @MockitoBean
    private UserPersistencePort userPersistencePort;

    @Test
    void shouldReturnActiveSubscriptionForUser() {
        UUID userId = UUID.randomUUID();
        IndividualSubscription sub = new IndividualSubscription(
                UUID.randomUUID(),
                userId,
                "Individual Plan",
                BigDecimal.ZERO,
                true,
                Instant.now().plusSeconds(3600),
                Instant.now(),
                Instant.now(),
                10,
                null
        );

        when(getActiveSubscriptionUseCase.getActiveSubscription(userId)).thenReturn(Optional.of(sub));

        webTestClient.get()
                .uri("/api/users/{user_id}/subscription", userId)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.type").isEqualTo("INDIVIDUAL")
                .jsonPath("$.name").isEqualTo("Individual Plan")
                .jsonPath("$.max_objects").isEqualTo(10);
    }

    @Test
    void shouldReturn404WhenNoActiveSubscriptionExists() {
        UUID userId = UUID.randomUUID();
        when(getActiveSubscriptionUseCase.getActiveSubscription(userId)).thenReturn(Optional.empty());

        webTestClient.get()
                .uri("/api/users/{user_id}/subscription", userId)
                .accept(MediaType.APPLICATION_JSON)
                .exchange()
                .expectStatus().isNotFound()
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("ACTIVE_SUBSCRIPTION_NOT_FOUND");
    }

    @Test
    void shouldSubscribeIndividualUserSuccessfully() {
        UUID userId = UUID.randomUUID();
        UserAccount user = UserAccount.restoreAccount(
                userId, "First", "Last", "email@test.com", "user", "pwd",
                UserRole.INDIVIDUAL, true, false, Instant.now(), Instant.now()
        );

        IndividualSubscription sub = new IndividualSubscription(
                UUID.randomUUID(),
                userId,
                "Gold Plan",
                BigDecimal.valueOf(9.99),
                true,
                Instant.now().plusSeconds(3600),
                Instant.now(),
                Instant.now(),
                50,
                null
        );

        when(userPersistencePort.findById(userId)).thenReturn(Optional.of(user));
        when(subscribeUserUseCase.subscribeIndividual(eq(userId), eq("Gold Plan"), eq(BigDecimal.valueOf(9.99)), any(Instant.class), eq(50), eq(null)))
                .thenReturn(sub);

        String requestBody = """
                {
                    "name": "Gold Plan",
                    "price_per_month": 9.99,
                    "duration_days": 30,
                    "max_objects": 50
                }
                """;

        webTestClient.post()
                .uri("/api/users/{user_id}/subscription", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.type").isEqualTo("INDIVIDUAL")
                .jsonPath("$.name").isEqualTo("Gold Plan")
                .jsonPath("$.price_per_month").isEqualTo(9.99)
                .jsonPath("$.max_objects").isEqualTo(50);
    }

    @Test
    void shouldSubscribeDeveloperUserSuccessfully() {
        UUID userId = UUID.randomUUID();
        UserAccount user = UserAccount.restoreAccount(
                userId, "First", "Last", "email@test.com", "user", "pwd",
                UserRole.DEVELOPER, true, false, Instant.now(), Instant.now()
        );

        DeveloperSubscription sub = new DeveloperSubscription(
                UUID.randomUUID(),
                userId,
                "Dev Plan",
                BigDecimal.valueOf(19.99),
                true,
                Instant.now().plusSeconds(3600),
                Instant.now(),
                Instant.now(),
                5,
                20
        );

        when(userPersistencePort.findById(userId)).thenReturn(Optional.of(user));
        when(subscribeUserUseCase.subscribeDeveloper(eq(userId), eq("Dev Plan"), eq(BigDecimal.valueOf(19.99)), any(Instant.class), eq(5), eq(20)))
                .thenReturn(sub);

        String requestBody = """
                {
                    "name": "Dev Plan",
                    "price_per_month": 19.99,
                    "duration_days": 30,
                    "max_platforms": 5,
                    "max_objects_per_platform": 20
                }
                """;

        webTestClient.post()
                .uri("/api/users/{user_id}/subscription", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue(requestBody)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.type").isEqualTo("DEVELOPER")
                .jsonPath("$.name").isEqualTo("Dev Plan")
                .jsonPath("$.price_per_month").isEqualTo(19.99)
                .jsonPath("$.max_platforms").isEqualTo(5)
                .jsonPath("$.max_objects_per_platform").isEqualTo(20);
    }
}
