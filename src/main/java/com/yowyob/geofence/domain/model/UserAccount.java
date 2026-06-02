package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Domain model for platform users and super administrators.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public final class UserAccount extends GenericUser {

    private boolean active;
    private boolean suspended;

    private UserAccount(
            UUID id,
            String first_name,
            String last_name,
            String email,
            String username,
            String password_hash,
            UserRole role,
            boolean active,
            boolean suspended,
            Instant created_at,
            Instant updated_at
    ) {
        super(id, first_name, last_name, email, username, password_hash, role, created_at, updated_at);
        this.active = active;
        this.suspended = suspended;
    }

    /**
     * Factory method used when creating a fresh account.
     *
     * @return active account
     */
    public static UserAccount createAccount(
            String first_name,
            String last_name,
            String email,
            String username,
            String password_hash,
            UserRole role
    ) {
        Instant now = Instant.now();
        return new UserAccount(
                UUID.randomUUID(),
                first_name,
                last_name,
                email,
                username,
                password_hash,
                role,
                true,
                false,
                now,
                now
        );
    }

    /**
     * Factory method used to restore an existing account from persistence.
     */
    public static UserAccount restoreAccount(
            UUID id,
            String first_name,
            String last_name,
            String email,
            String username,
            String password_hash,
            UserRole role,
            boolean active,
            boolean suspended,
            Instant created_at,
            Instant updated_at
    ) {
        return new UserAccount(id, first_name, last_name, email, username, password_hash, role, active, suspended, created_at, updated_at);
    }

    /**
     * Marks this account as deleted.
     */
    public void deleteAccount() {
        this.active = false;
    }

    public boolean isActive() {
        return active;
    }

    public boolean isSuspended() {
        return suspended;
    }

    public void suspend() {
        this.suspended = true;
    }

    public void activate() {
        this.suspended = false;
    }
}
