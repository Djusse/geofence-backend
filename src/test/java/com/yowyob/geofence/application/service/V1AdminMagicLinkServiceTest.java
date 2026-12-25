package com.yowyob.geofence.application.service;

import com.yowyob.geofence.config.AdminLinkProperties;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponseAuthentificationV1;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AdminMagicLinkNonceEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.repository.AdminMagicLinkNonceJpaRepository;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;
import org.springframework.web.server.ResponseStatusException;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class V1AdminMagicLinkServiceTest {

    private AdminLinkProperties props;
    private StringRedisTemplate redis;
    private ValueOperations<String, String> valueOps;
    private UserPersistencePort users;
    private JwtTokenProvider jwt;
    private AdminMagicLinkNonceJpaRepository nonceRepository;
    private V1AdminMagicLinkService service;

    private UserAccount superAdmin;

    @BeforeEach
    void setUp() {
        props = new AdminLinkProperties();
        props.setSecret("test-admin-link-secret-min-32-characters");
        props.setTtlMinutes(-1);
        props.setFrontendUrl("http://localhost:3000");

        redis = mock(StringRedisTemplate.class);
        valueOps = mock(ValueOperations.class);
        when(redis.opsForValue()).thenReturn(valueOps);
        when(valueOps.get(anyString())).thenReturn(null);

        // Redis is injected through an ObjectProvider: the cache is optional.
        @SuppressWarnings("unchecked")
        ObjectProvider<StringRedisTemplate> redisProvider = mock(ObjectProvider.class);
        when(redisProvider.getIfAvailable()).thenReturn(redis);

        users = mock(UserPersistencePort.class);
        jwt = mock(JwtTokenProvider.class);
        nonceRepository = mock(AdminMagicLinkNonceJpaRepository.class);

        service = new V1AdminMagicLinkService(props, redisProvider, users, jwt, nonceRepository);

        superAdmin = UserAccount.createAccount(
                "Super", "Admin", "admin@test.com", "superadmin", "hash", UserRole.SUPER_ADMIN
        );
        when(users.findAllByRole(UserRole.SUPER_ADMIN)).thenReturn(List.of(superAdmin));
        when(users.findById(superAdmin.id())).thenReturn(Optional.of(superAdmin));
        when(jwt.createToken(superAdmin.id(), superAdmin.role(), null)).thenReturn("jwt-token");
        when(jwt.tokenExpirationInstant()).thenReturn(Instant.parse("2026-06-13T00:00:00Z"));
    }

    @Test
    void permanentTokenAcceptedWhenNonceMissingFromDatabase() {
        when(nonceRepository.save(any(AdminMagicLinkNonceEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        V1AdminMagicLinkService.MagicLinkResult generated = service.generate();
        String token = generated.url().substring(generated.url().indexOf("token=") + 6);

        when(nonceRepository.findById(anyString())).thenReturn(Optional.empty());
        // generate() a déjà persisté le nonce ; on ne compte que la ré-inscription à la validation.
        org.mockito.Mockito.clearInvocations(nonceRepository);

        ReponseAuthentificationV1 response = service.validate(token, "127.0.0.1", "test");

        assertThat(response.token()).isEqualTo("jwt-token");
        verify(nonceRepository).save(any(AdminMagicLinkNonceEntity.class));
    }

    @Test
    void permanentTokenAcceptedAfterRevocationAndAutoRestored() {
        when(nonceRepository.save(any(AdminMagicLinkNonceEntity.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        V1AdminMagicLinkService.MagicLinkResult generated = service.generate();
        String token = generated.url().substring(generated.url().indexOf("token=") + 6);

        AdminMagicLinkNonceEntity revoked = new AdminMagicLinkNonceEntity();
        revoked.setNonce("stored-nonce");
        revoked.setUserId(superAdmin.id());
        revoked.setExpiresAt(Instant.parse("2999-12-31T23:59:59Z"));
        revoked.setRevoked(true);
        revoked.setCreatedAt(Instant.now());

        when(nonceRepository.findById(anyString())).thenAnswer(invocation -> {
            String nonce = invocation.getArgument(0);
            revoked.setNonce(nonce);
            return Optional.of(revoked);
        });

        ReponseAuthentificationV1 response = service.validate(token, "127.0.0.1", "test");

        assertThat(response.token()).isEqualTo("jwt-token");
        assertThat(revoked.isRevoked()).isFalse();
        verify(nonceRepository).save(revoked);
    }

    @Test
    void revokeAllIsNoOpInPermanentMode() {
        service.revokeAll();

        verify(nonceRepository, never()).revokeAll();
        verify(redis, never()).delete(anyString());
    }

    @Test
    void ttlTokenRejectedWhenNonceMissing() {
        props.setTtlMinutes(60);
        when(nonceRepository.findByNonceAndRevokedFalse(anyString())).thenReturn(Optional.empty());

        V1AdminMagicLinkService.MagicLinkResult generated = service.generate();
        String token = generated.url().substring(generated.url().indexOf("token=") + 6);

        assertThatThrownBy(() -> service.validate(token, "127.0.0.1", "test"))
                .isInstanceOf(ResponseStatusException.class)
                .hasMessageContaining("révoqué");
    }
}
