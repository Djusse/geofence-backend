package com.yowyob.geofence.infrastructure.adapter.in.web.controller;

import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.port.in.DeleteUserUseCase;
import com.yowyob.geofence.domain.port.in.LoginUseCase;
import com.yowyob.geofence.domain.port.in.RegisterUserUseCase;
import com.yowyob.geofence.domain.port.in.ResetPasswordUseCase;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.LoginRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.RegisterUserRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.ResetPasswordRequest;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.UserResponse;
import com.yowyob.geofence.infrastructure.adapter.in.web.mapper.UserResponseMapper;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

import java.util.UUID;

/**
 * REST controller exposing user management endpoints.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@RestController
@RequestMapping("/api/users")
public class UserController {

    private final RegisterUserUseCase register_user_use_case;
    private final LoginUseCase login_use_case;
    private final ResetPasswordUseCase reset_password_use_case;
    private final DeleteUserUseCase delete_user_use_case;

    public UserController(
            RegisterUserUseCase register_user_use_case,
            LoginUseCase login_use_case,
            ResetPasswordUseCase reset_password_use_case,
            DeleteUserUseCase delete_user_use_case
    ) {
        this.register_user_use_case = register_user_use_case;
        this.login_use_case = login_use_case;
        this.reset_password_use_case = reset_password_use_case;
        this.delete_user_use_case = delete_user_use_case;
    }

    @PostMapping("/register")
    public Mono<ResponseEntity<UserResponse>> register(@Valid @RequestBody RegisterUserRequest request) {
        UserAccount user_account = register_user_use_case.register(
                request.first_name(),
                request.last_name(),
                request.email(),
                request.username(),
                request.password(),
                request.role()
        );
        return Mono.just(ResponseEntity.ok(UserResponseMapper.toResponse(user_account)));
    }

    @PostMapping("/login")
    public Mono<ResponseEntity<UserResponse>> login(@Valid @RequestBody LoginRequest request) {
        UserAccount user_account = login_use_case.login(request.email(), request.password());
        return Mono.just(ResponseEntity.ok(UserResponseMapper.toResponse(user_account)));
    }

    @PostMapping("/reset-password")
    public Mono<ResponseEntity<Void>> resetPassword(@Valid @RequestBody ResetPasswordRequest request) {
        reset_password_use_case.resetPassword(request.username(), request.new_password());
        return Mono.just(ResponseEntity.noContent().build());
    }

    @DeleteMapping("/{user_id}")
    public Mono<ResponseEntity<Void>> deleteUser(@PathVariable UUID user_id) {
        delete_user_use_case.deleteAccount(user_id);
        return Mono.just(ResponseEntity.noContent().build());
    }
}
