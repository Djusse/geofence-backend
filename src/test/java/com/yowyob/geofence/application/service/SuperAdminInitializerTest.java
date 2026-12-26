package com.yowyob.geofence.application.service;

import com.yowyob.geofence.config.SuperAdminProperties;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.PasswordHasherPort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SuperAdminInitializerTest {

    private final UserPersistencePort users = mock(UserPersistencePort.class);
    private final PasswordHasherPort hasher = mock(PasswordHasherPort.class);
    private SuperAdminInitializer initializer;

    @BeforeEach
    void setUp() {
        initializer = new SuperAdminInitializer(users, hasher, new SuperAdminProperties());
        when(hasher.hash("MotDePasse")).thenReturn("hash-defaut");
    }

    @Test
    void createsTheAccountWhenThereIsNone() {
        when(users.findAllByRole(UserRole.SUPER_ADMIN)).thenReturn(List.of());
        initializer.run(null);
        assertInitialized();
    }

    @Test
    void replacesTheMigrationMarker() {
        when(users.findAllByRole(UserRole.SUPER_ADMIN)).thenReturn(List.of(admin("ancien@geofence.io", "{INITIAL}")));
        initializer.run(null);
        assertInitialized();
    }

    @Test
    void neverOverwritesAPasswordAlreadyChosen() {
        when(users.findAllByRole(UserRole.SUPER_ADMIN)).thenReturn(List.of(admin("moi@exemple.com", "hash-choisi")));
        initializer.run(null);
        verify(users, never()).save(any());
    }

    private void assertInitialized() {
        ArgumentCaptor<UserAccount> saved = ArgumentCaptor.forClass(UserAccount.class);
        verify(users).save(saved.capture());
        assertThat(saved.getValue().email()).isEqualTo("admin@yowfencer.com");
        assertThat(saved.getValue().passwordHash()).isEqualTo("hash-defaut");
        assertThat(saved.getValue().role()).isEqualTo(UserRole.SUPER_ADMIN);
        assertThat(saved.getValue().isEmailVerified()).isTrue();
    }

    private static UserAccount admin(String email, String hash) {
        return UserAccount.createAccount("Super", "Admin", email, "superadmin", hash, UserRole.SUPER_ADMIN);
    }
}
