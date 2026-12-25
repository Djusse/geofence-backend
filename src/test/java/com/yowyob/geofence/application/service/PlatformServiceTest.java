package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.PlatformAlreadyExistsException;
import com.yowyob.geofence.domain.exception.PlatformLimitExceededException;
import com.yowyob.geofence.domain.exception.PlatformNotFoundException;
import com.yowyob.geofence.domain.exception.SubscriptionNotFoundException;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformSummary;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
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
import static org.mockito.Mockito.when;

class PlatformServiceTest {

    @Test
    void shouldCreatePlatformSuccessfully() {
        PlatformPersistencePort platform_persistence = mock(PlatformPersistencePort.class);
        UserPersistencePort user_persistence = mock(UserPersistencePort.class);
        GetActiveSubscriptionUseCase active_sub_use_case = mock(GetActiveSubscriptionUseCase.class);

        UUID developer_id = UUID.randomUUID();
        UserAccount developer = UserAccount.restoreAccount(
                developer_id, "Dev", "Name", "dev@example.com", "devuser", "hash",
                UserRole.DEVELOPER, true, false, Instant.now(), Instant.now()
        );

        DeveloperSubscription sub = new DeveloperSubscription(
                UUID.randomUUID(), developer_id, "Default Developer", BigDecimal.ZERO,
                true, Instant.now().plus(Duration.ofDays(30)), Instant.now(), Instant.now(), 2, 5
        );

        when(user_persistence.findById(developer_id)).thenReturn(Optional.of(developer));
        when(platform_persistence.findByDeveloperIdAndName(developer_id, "Platform A")).thenReturn(Optional.empty());
        when(active_sub_use_case.getActiveSubscription(developer_id)).thenReturn(Optional.of(sub));
        when(platform_persistence.countByDeveloperId(developer_id)).thenReturn(0L);
        when(platform_persistence.save(any(Platform.class))).thenAnswer(inv -> inv.getArgument(0));

        PlatformService service = new PlatformService(platform_persistence, user_persistence, active_sub_use_case);
        Platform result = service.createPlatform(developer_id, "Platform A", "Description");

        assertThat(result).isNotNull();
        assertThat(result.developer_id()).isEqualTo(developer_id);
        assertThat(result.name()).isEqualTo("Platform A");
        assertThat(result.description()).isEqualTo("Description");
    }

    @Test
    void shouldThrowExceptionWhenPlatformLimitExceeded() {
        PlatformPersistencePort platform_persistence = mock(PlatformPersistencePort.class);
        UserPersistencePort user_persistence = mock(UserPersistencePort.class);
        GetActiveSubscriptionUseCase active_sub_use_case = mock(GetActiveSubscriptionUseCase.class);

        UUID developer_id = UUID.randomUUID();
        UserAccount developer = UserAccount.restoreAccount(
                developer_id, "Dev", "Name", "dev@example.com", "devuser", "hash",
                UserRole.DEVELOPER, true, false, Instant.now(), Instant.now()
        );

        DeveloperSubscription sub = new DeveloperSubscription(
                UUID.randomUUID(), developer_id, "Default Developer", BigDecimal.ZERO,
                true, Instant.now().plus(Duration.ofDays(30)), Instant.now(), Instant.now(), 1, 5
        );

        when(user_persistence.findById(developer_id)).thenReturn(Optional.of(developer));
        when(platform_persistence.findByDeveloperIdAndName(developer_id, "Platform B")).thenReturn(Optional.empty());
        when(active_sub_use_case.getActiveSubscription(developer_id)).thenReturn(Optional.of(sub));
        when(platform_persistence.countByDeveloperId(developer_id)).thenReturn(1L);

        PlatformService service = new PlatformService(platform_persistence, user_persistence, active_sub_use_case);

        assertThatThrownBy(() -> service.createPlatform(developer_id, "Platform B", "Description"))
                .isInstanceOf(PlatformLimitExceededException.class)
                .hasMessageContaining("Platform limit reached");
    }

    @Test
    void shouldThrowExceptionWhenNameIsDuplicated() {
        PlatformPersistencePort platform_persistence = mock(PlatformPersistencePort.class);
        UserPersistencePort user_persistence = mock(UserPersistencePort.class);
        GetActiveSubscriptionUseCase active_sub_use_case = mock(GetActiveSubscriptionUseCase.class);

        UUID developer_id = UUID.randomUUID();
        UserAccount developer = UserAccount.restoreAccount(
                developer_id, "Dev", "Name", "dev@example.com", "devuser", "hash",
                UserRole.DEVELOPER, true, false, Instant.now(), Instant.now()
        );

        Platform existing = Platform.create(developer_id, "Platform A", "desc");

        when(user_persistence.findById(developer_id)).thenReturn(Optional.of(developer));
        when(platform_persistence.findByDeveloperIdAndName(developer_id, "Platform A")).thenReturn(Optional.of(existing));

        PlatformService service = new PlatformService(platform_persistence, user_persistence, active_sub_use_case);

        assertThatThrownBy(() -> service.createPlatform(developer_id, "Platform A", "desc"))
                .isInstanceOf(PlatformAlreadyExistsException.class)
                .hasMessageContaining("Platform name already exists");
    }

    @Test
    void shouldConfigureWebhookSuccessfully() {
        PlatformPersistencePort platform_persistence = mock(PlatformPersistencePort.class);
        UserPersistencePort user_persistence = mock(UserPersistencePort.class);
        GetActiveSubscriptionUseCase active_sub_use_case = mock(GetActiveSubscriptionUseCase.class);

        UUID platform_id = UUID.randomUUID();
        Platform platform = new Platform(platform_id, UUID.randomUUID(), "Platform A", "desc", true, Instant.now(), Instant.now(), null);

        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(platform));
        when(platform_persistence.save(any(Platform.class))).thenAnswer(inv -> inv.getArgument(0));

        PlatformService service = new PlatformService(platform_persistence, user_persistence, active_sub_use_case);
        Platform result = service.configureWebhook(platform_id, "https://example.com/webhook", "mysecret");

        assertThat(result.webhook()).isNotNull();
        assertThat(result.webhook().url()).isEqualTo("https://example.com/webhook");
        assertThat(result.webhook().secret()).isEqualTo("mysecret");
    }

    @Test
    void shouldGetPlatformSummaryCorrectly() {
        PlatformPersistencePort platform_persistence = mock(PlatformPersistencePort.class);
        UserPersistencePort user_persistence = mock(UserPersistencePort.class);
        GetActiveSubscriptionUseCase active_sub_use_case = mock(GetActiveSubscriptionUseCase.class);

        UUID developer_id = UUID.randomUUID();
        UserAccount developer = UserAccount.restoreAccount(
                developer_id, "Dev", "Name", "dev@example.com", "devuser", "hash",
                UserRole.DEVELOPER, true, false, Instant.now(), Instant.now()
        );

        DeveloperSubscription sub = new DeveloperSubscription(
                UUID.randomUUID(), developer_id, "Default Developer", BigDecimal.ZERO,
                true, Instant.now().plus(Duration.ofDays(30)), Instant.now(), Instant.now(), 3, 5
        );

        when(user_persistence.findById(developer_id)).thenReturn(Optional.of(developer));
        when(active_sub_use_case.getActiveSubscription(developer_id)).thenReturn(Optional.of(sub));
        when(platform_persistence.countByDeveloperId(developer_id)).thenReturn(2L);
        when(platform_persistence.countByDeveloperIdAndActive(developer_id, true)).thenReturn(2L);
        when(platform_persistence.countByDeveloperIdAndActive(developer_id, false)).thenReturn(0L);

        PlatformService service = new PlatformService(platform_persistence, user_persistence, active_sub_use_case);
        PlatformSummary summary = service.getPlatformSummary(developer_id);

        assertThat(summary.total_platforms()).isEqualTo(2L);
        assertThat(summary.active_platforms()).isEqualTo(2L);
        assertThat(summary.inactive_platforms()).isEqualTo(0L);
        // Un développeur = une plateforme (PlatformSummary.forDeveloper), quel que soit l'abonnement.
        assertThat(summary.max_platforms_allowed()).isEqualTo(1);
        assertThat(summary.remaining_slots()).isEqualTo(0L);
    }
}
