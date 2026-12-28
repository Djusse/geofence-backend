package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.UserEntity;

/**
 * Maps user data between domain and persistence layers.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class UserPersistenceMapper {

    private UserPersistenceMapper() {
    }

    public static UserEntity toEntity(UserAccount user_account) {
        UserEntity entity = new UserEntity();
        entity.setId(user_account.id());
        entity.setFirstName(user_account.firstName());
        entity.setLastName(user_account.lastName());
        entity.setEmail(user_account.email());
        entity.setUsername(user_account.username());
        entity.setPasswordHash(user_account.passwordHash());
        entity.setRole(user_account.role());
        entity.setActive(user_account.isActive());
        entity.setSuspended(user_account.isSuspended());
        entity.setSuspensionReason(user_account.suspensionReason());
        entity.setEmailVerified(user_account.isEmailVerified());
        entity.setCreatedAt(user_account.createdAt());
        entity.setUpdatedAt(user_account.updatedAt());
        entity.setLastLoginAt(user_account.lastLoginAt());
        entity.setLocale(user_account.getLocale());
        entity.setTimezone(user_account.getTimezone());
        entity.setEmailNotifications(user_account.isEmailNotifications());
        entity.setDailySummary(user_account.isDailySummary());
        entity.setTheme(user_account.getTheme());
        entity.setPhotoPath(user_account.getPhotoPath());
        return entity;
    }

    public static UserAccount toDomain(UserEntity entity) {
        UserAccount user_account = UserAccount.restoreAccount(
                entity.getId(),
                entity.getFirstName(),
                entity.getLastName(),
                entity.getEmail(),
                entity.getUsername(),
                entity.getPasswordHash(),
                entity.getRole(),
                entity.isActive(),
                entity.isSuspended(),
                entity.getSuspensionReason(),
                entity.isEmailVerified(),
                entity.getLocale(),
                entity.getTimezone(),
                entity.isEmailNotifications(),
                entity.isDailySummary(),
                entity.getTheme(),
                entity.getCreatedAt(),
                entity.getUpdatedAt()
        );
        user_account.setPhotoPath(entity.getPhotoPath());
        return user_account;
    }
}
