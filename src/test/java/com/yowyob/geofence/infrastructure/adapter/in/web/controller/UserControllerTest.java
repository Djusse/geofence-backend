package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.exception.SuperAdminLimitExceededException;
import com.yowyob.geofence.domain.exception.SuspendedAccountException;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.DeleteUserUseCase;
import com.yowyob.geofence.domain.port.in.LoginUseCase;
import com.yowyob.geofence.domain.port.in.RegisterUserUseCase;
import com.yowyob.geofence.domain.port.in.ResetPasswordUseCase;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webflux.test.autoconfigure.WebFluxTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.reactive.server.WebTestClient;

import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.when;

/**
 * Web tests for {@link UserController}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@WebFluxTest(UserController.class)
@Import(GlobalExceptionHandler.class)
class UserControllerTest {

    @Autowired
    private WebTestClient web_test_client;

    @MockitoBean
    private RegisterUserUseCase register_user_use_case;

    @MockitoBean
    private LoginUseCase login_use_case;

    @MockitoBean
    private ResetPasswordUseCase reset_password_use_case;

    @MockitoBean
    private DeleteUserUseCase delete_user_use_case;

    @Test
    void shouldRegisterUserAndReturnRole() {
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
        when(register_user_use_case.register(any(), any(), any(), any(), any(), any())).thenReturn(account);

        web_test_client.post()
                .uri("/api/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "first_name":"John",
                          "last_name":"Doe",
                          "email":"john@example.com",
                          "username":"johnny",
                          "password":"secret",
                          "role":"DEVELOPER"
                        }
                        """)
                .exchange()
                .expectStatus().isOk()
                .expectBody()
                .jsonPath("$.email").isEqualTo("john@example.com")
                .jsonPath("$.role").isEqualTo("DEVELOPER");
    }

    @Test
    void shouldReturnConflictWhenSuperAdminLimitIsExceeded() {
        doThrow(new SuperAdminLimitExceededException("Super admin limit reached."))
                .when(register_user_use_case)
                .register(any(), any(), any(), any(), any(), any());

        web_test_client.post()
                .uri("/api/users/register")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "first_name":"Super",
                          "last_name":"Admin",
                          "email":"admin@example.com",
                          "username":"admin",
                          "password":"secret",
                          "role":"SUPER_ADMIN"
                        }
                        """)
                .exchange()
                .expectStatus().isEqualTo(409)
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("SUPER_ADMIN_LIMIT_EXCEEDED");
    }

    @Test
    void shouldReturnUnauthorizedWhenAccountIsSuspendedOnLogin() {
        doThrow(new SuspendedAccountException("Account is suspended."))
                .when(login_use_case)
                .login(any(), any());

        web_test_client.post()
                .uri("/api/users/login")
                .contentType(MediaType.APPLICATION_JSON)
                .bodyValue("""
                        {
                          "email":"john@example.com",
                          "password":"secret"
                        }
                        """)
                .exchange()
                .expectStatus().isUnauthorized()
                .expectBody()
                .jsonPath("$.error_code").isEqualTo("AUTHENTICATION_ERROR")
                .jsonPath("$.message").isEqualTo("Account is suspended.");
    }
}
