package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.Objects;
import java.util.UUID;

/**
 * Abstract domain model shared by all users.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public abstract class GenericUser {

    private final UUID id;
    private String first_name;
    private String last_name;
    private String email;
    private final String username;
    private final UserRole role;
    private final Instant created_at;
    private String password_hash;
    private Instant last_login_at;
    private Instant updated_at;

    protected GenericUser(
            UUID id,
            String first_name,
            String last_name,
            String email,
            String username,
            String password_hash,
            UserRole role,
            Instant created_at,
            Instant updated_at
    ) {
        this.id = Objects.requireNonNull(id);
        this.first_name = Objects.requireNonNull(first_name);
        this.last_name = Objects.requireNonNull(last_name);
        this.email = Objects.requireNonNull(email);
        this.username = Objects.requireNonNull(username);
        this.password_hash = Objects.requireNonNull(password_hash);
        this.role = Objects.requireNonNull(role);
        this.created_at = Objects.requireNonNull(created_at);
        this.updated_at = Objects.requireNonNull(updated_at);
    }

    /**
     * Updates profile basic info.
     */
    public void updateProfile(String first_name, String last_name) {
        this.first_name = Objects.requireNonNull(first_name);
        this.last_name = Objects.requireNonNull(last_name);
        this.updated_at = Instant.now();
    }

    /**
     * Updates email.
     */
    public void updateEmail(String email) {
        this.email = Objects.requireNonNull(email);
        this.updated_at = Instant.now();
    }

    /**
     * Marks a successful login event.
     */
    public void login() {
        this.last_login_at = Instant.now();
        this.updated_at = Instant.now();
    }

    /**
     * Replaces the current password hash.
     *
     * @param new_password_hash validated password hash
     */
    public void resetPassword(String new_password_hash) {
        this.password_hash = Objects.requireNonNull(new_password_hash);
        this.updated_at = Instant.now();
    }

    public UUID id() {
        return id;
    }

    public String firstName() {
        return first_name;
    }

    public String lastName() {
        return last_name;
    }

    public String email() {
        return email;
    }

    public String username() {
        return username;
    }

    public String passwordHash() {
        return password_hash;
    }

    public UserRole role() {
        return role;
    }

    public Instant lastLoginAt() {
        return last_login_at;
    }

    public Instant createdAt() {
        return created_at;
    }

    public Instant updatedAt() {
        return updated_at;
    }
}
