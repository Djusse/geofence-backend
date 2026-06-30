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
    private String suspension_reason;
    private boolean email_verified;
    private String locale = "fr";
    private String timezone = "Europe/Paris";
    private boolean emailNotifications = true;
    private boolean dailySummary = false;
    private String theme = "auto";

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
            String suspension_reason,
            boolean email_verified,
            String locale,
            String timezone,
            boolean emailNotifications,
            boolean dailySummary,
            String theme,
            Instant created_at,
            Instant updated_at
    ) {
        super(id, first_name, last_name, email, username, password_hash, role, created_at, updated_at);
        this.active = active;
        this.suspended = suspended;
        this.suspension_reason = suspension_reason;
        this.email_verified = email_verified;
        this.locale = locale != null ? locale : "fr";
        this.timezone = timezone != null ? timezone : "Europe/Paris";
        this.emailNotifications = emailNotifications;
        this.dailySummary = dailySummary;
        this.theme = theme != null ? theme : "auto";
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
                null,
                true,
                "fr",
                "Europe/Paris",
                true,
                false,
                "auto",
                now,
                now
        );
    }

    public static UserAccount createPendingVerificationAccount(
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
                null,
                false,
                "fr",
                "Europe/Paris",
                true,
                false,
                "auto",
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
        return new UserAccount(id, first_name, last_name, email, username, password_hash, role, active, suspended, null, true, "fr", "Europe/Paris", true, false, "auto", created_at, updated_at);
    }

    /**
     * Factory method used to restore an existing account from persistence with preferences.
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
            String suspension_reason,
            String locale,
            String timezone,
            boolean emailNotifications,
            boolean dailySummary,
            String theme,
            Instant created_at,
            Instant updated_at
    ) {
        return restoreAccount(id, first_name, last_name, email, username, password_hash, role, active, suspended, suspension_reason, true, locale, timezone, emailNotifications, dailySummary, theme, created_at, updated_at);
    }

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
            String suspension_reason,
            boolean email_verified,
            String locale,
            String timezone,
            boolean emailNotifications,
            boolean dailySummary,
            String theme,
            Instant created_at,
            Instant updated_at
    ) {
        return new UserAccount(id, first_name, last_name, email, username, password_hash, role, active, suspended, suspension_reason, email_verified, locale, timezone, emailNotifications, dailySummary, theme, created_at, updated_at);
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

    public void suspend(String reason) {
        this.suspended = true;
        this.suspension_reason = reason;
    }

    public void activate() {
        this.suspended = false;
        this.suspension_reason = null;
    }

    public String suspensionReason() {
        return suspension_reason;
    }

    public boolean isEmailVerified() {
        return email_verified;
    }

    public void markEmailVerified() {
        this.email_verified = true;
    }

    public void markEmailUnverified() {
        this.email_verified = false;
    }

    public String getLocale() {
        return locale;
    }

    public void setLocale(String locale) {
        this.locale = locale;
    }

    public String getTimezone() {
        return timezone;
    }

    public void setTimezone(String timezone) {
        this.timezone = timezone;
    }

    public boolean isEmailNotifications() {
        return emailNotifications;
    }

    public void setEmailNotifications(boolean emailNotifications) {
        this.emailNotifications = emailNotifications;
    }

    public boolean isDailySummary() {
        return dailySummary;
    }

    public void setDailySummary(boolean dailySummary) {
        this.dailySummary = dailySummary;
    }

    public String getTheme() {
        return theme;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }
}
