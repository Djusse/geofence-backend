package com.yowyob.geofence.application.service;

import com.yowyob.geofence.config.SuperAdminProperties;
import com.yowyob.geofence.domain.exception.InvalidCredentialsException;
import com.yowyob.geofence.domain.exception.SuperAdminLimitExceededException;
import com.yowyob.geofence.domain.exception.UserAlreadyExistsException;
import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.exception.SuspendedAccountException;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.PasswordHasherPort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.domain.port.in.SubscribeUserUseCase;
import org.junit.jupiter.api.Test;

import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit tests for {@link UserManagementService}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
class UserManagementServiceTest {

    @Test
    void shouldRegisterUserWhenDataIsValid() {
        UserPersistencePort persistence_port = mock(UserPersistencePort.class);
        PasswordHasherPort hasher_port = mock(PasswordHasherPort.class);
        SuperAdminProperties properties = propertiesWithLimit(1);

        when(persistence_port.existsByEmail("john@example.com")).thenReturn(false);
        when(persistence_port.existsByUsername("johnny")).thenReturn(false);
        when(hasher_port.hash("secret")).thenReturn("hashed");
        when(persistence_port.save(any(UserAccount.class))).thenAnswer(invocation -> invocation.getArgument(0));

        UserManagementService service = new UserManagementService(
                persistence_port,
                hasher_port,
                properties,
                mock(SubscribeUserUseCase.class),
                mock(com.yowyob.geofence.domain.port.out.KernelClientPort.class)
        );

        UserAccount account = service.register(
                "John",
                "Doe",
                "john@example.com",
                "johnny",
                "secret",
                UserRole.DEVELOPER
        );

        assertThat(account.email()).isEqualTo("john@example.com");
        assertThat(account.role()).isEqualTo(UserRole.DEVELOPER);
        assertThat(account.isActive()).isTrue();
    }

    @Test
    void shouldThrowWhenEmailAlreadyExists() {
        UserPersistencePort persistence_port = mock(UserPersistencePort.class);
        PasswordHasherPort hasher_port = mock(PasswordHasherPort.class);
        SuperAdminProperties properties = propertiesWithLimit(1);

        UserAccount existingAccount = UserAccount.restoreAccount(
                UUID.randomUUID(),
                "Existing",
                "User",
                "exists@example.com",
                "existing",
                "hash",
                UserRole.INDIVIDUAL,
                true,
                false,
                java.time.Instant.now(),
                java.time.Instant.now()
        );
        when(persistence_port.findByEmail("exists@example.com")).thenReturn(Optional.of(existingAccount));
        UserManagementService service = new UserManagementService(
                persistence_port,
                hasher_port,
                properties,
                mock(SubscribeUserUseCase.class),
                mock(com.yowyob.geofence.domain.port.out.KernelClientPort.class)
        );

        assertThatThrownBy(() -> service.register(
                "John",
                "Doe",
                "exists@example.com",
                "johnny",
                "secret",
                UserRole.INDIVIDUAL
        )).isInstanceOf(UserAlreadyExistsException.class);
    }

    @Test
    void shouldThrowWhenSuperAdminLimitIsExceeded() {
        UserPersistencePort persistence_port = mock(UserPersistencePort.class);
        PasswordHasherPort hasher_port = mock(PasswordHasherPort.class);
        SuperAdminProperties properties = propertiesWithLimit(1);

        when(persistence_port.existsByEmail("admin@example.com")).thenReturn(false);
        when(persistence_port.existsByUsername("admin")).thenReturn(false);
        when(persistence_port.countActiveByRole(UserRole.SUPER_ADMIN)).thenReturn(1L);
        UserManagementService service = new UserManagementService(
                persistence_port,
                hasher_port,
                properties,
                mock(SubscribeUserUseCase.class),
                mock(com.yowyob.geofence.domain.port.out.KernelClientPort.class)
        );

        assertThatThrownBy(() -> service.register(
                "Super",
                "Admin",
                "admin@example.com",
                "admin",
                "secret",
                UserRole.SUPER_ADMIN
        )).isInstanceOf(SuperAdminLimitExceededException.class);
    }

    @Test
    void shouldThrowWhenLoginPasswordIsInvalid() {
        UserPersistencePort persistence_port = mock(UserPersistencePort.class);
        PasswordHasherPort hasher_port = mock(PasswordHasherPort.class);
        SuperAdminProperties properties = propertiesWithLimit(1);

        UserAccount account = UserAccount.restoreAccount(
                UUID.randomUUID(),
                "John",
                "Doe",
                "john@example.com",
                "johnny",
                "hashed",
                UserRole.DEVELOPER,
                true,
                false,
                java.time.Instant.now(),
                java.time.Instant.now()
        );
        when(persistence_port.findByEmail("john@example.com")).thenReturn(Optional.of(account));
        when(hasher_port.matches("bad-password", "hashed")).thenReturn(false);

        UserManagementService service = new UserManagementService(
                persistence_port,
                hasher_port,
                properties,
                mock(SubscribeUserUseCase.class),
                mock(com.yowyob.geofence.domain.port.out.KernelClientPort.class)
        );

        assertThatThrownBy(() -> service.login("john@example.com", "bad-password"))
                .isInstanceOf(InvalidCredentialsException.class);
    }

    @Test
    void shouldThrowWhenResetPasswordUserDoesNotExist() {
        UserPersistencePort persistence_port = mock(UserPersistencePort.class);
        PasswordHasherPort hasher_port = mock(PasswordHasherPort.class);
        SuperAdminProperties properties = propertiesWithLimit(1);
        when(persistence_port.findByUsername("unknown")).thenReturn(Optional.empty());

        UserManagementService service = new UserManagementService(
                persistence_port,
                hasher_port,
                properties,
                mock(SubscribeUserUseCase.class),
                mock(com.yowyob.geofence.domain.port.out.KernelClientPort.class)
        );

        assertThatThrownBy(() -> service.resetPassword("unknown", "new-password"))
                .isInstanceOf(UserNotFoundException.class);
    }

    @Test
    void shouldThrowWhenAccountIsSuspendedOnLogin() {
        UserPersistencePort persistence_port = mock(UserPersistencePort.class);
        PasswordHasherPort hasher_port = mock(PasswordHasherPort.class);
        SuperAdminProperties properties = propertiesWithLimit(1);

        UserAccount account = UserAccount.restoreAccount(
                UUID.randomUUID(),
                "John",
                "Doe",
                "john@example.com",
                "johnny",
                "hashed",
                UserRole.DEVELOPER,
                true,
                true, // suspended
                java.time.Instant.now(),
                java.time.Instant.now()
        );
        when(persistence_port.findByEmail("john@example.com")).thenReturn(Optional.of(account));

        UserManagementService service = new UserManagementService(
                persistence_port,
                hasher_port,
                properties,
                mock(SubscribeUserUseCase.class),
                mock(com.yowyob.geofence.domain.port.out.KernelClientPort.class)
        );

        assertThatThrownBy(() -> service.login("john@example.com", "secret"))
                .isInstanceOf(SuspendedAccountException.class);
    }

    private static SuperAdminProperties propertiesWithLimit(int limit) {
        SuperAdminProperties properties = new SuperAdminProperties();
        properties.setMaxActive(limit);
        return properties;
    }
}
