package com.yowyob.geofence.infrastructure.adapter.in.web.mapper;

import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.infrastructure.adapter.in.web.dto.UserResponse;

/**
 * Maps user domain models to HTTP response DTOs.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class UserResponseMapper {

    private UserResponseMapper() {
    }

    public static UserResponse toResponse(UserAccount user_account) {
        return new UserResponse(
                user_account.id(),
                user_account.firstName(),
                user_account.lastName(),
                user_account.email(),
                user_account.username(),
                user_account.role(),
                user_account.isActive(),
                user_account.isSuspended(),
                user_account.createdAt(),
                user_account.updatedAt()
        );
    }
}
