package com.yowyob.geofence.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Base abstract class for subscriptions.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public abstract class Subscription {
    private final UUID id;
    private final UUID userId;
    private String name;
    private BigDecimal pricePerMonth;
    /** Currency of {@link #pricePerMonth}; {@code null} when the subscription was not bought from a catalog plan. */
    private String currency;
    private boolean active;
    private Instant expirationDate;
    private final Instant createdAt;
    private Instant updatedAt;

    protected Subscription(
            UUID id,
            UUID userId,
            String name,
            BigDecimal pricePerMonth,
            boolean active,
            Instant expirationDate,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.userId = userId;
        this.name = name;
        this.pricePerMonth = pricePerMonth;
        this.active = active;
        this.expirationDate = expirationDate;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public void updateExpirationDate(Instant expirationDate) {
        this.expirationDate = expirationDate;
        this.updatedAt = Instant.now();
    }

    public void updateDetails(String name, BigDecimal price) {
        this.name = name;
        this.pricePerMonth = price;
        this.updatedAt = Instant.now();
    }

    public BigDecimal price() {
        return pricePerMonth;
    }

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public String name() {
        return name;
    }

    public String currency() {
        return currency;
    }

    public void updateCurrency(String currency) {
        this.currency = currency == null || currency.isBlank() ? null : currency.trim().toUpperCase(Locale.ROOT);
    }

    public BigDecimal pricePerMonth() {
        return pricePerMonth;
    }

    public boolean isActive() {
        if (active && isExpired()) {
            return false;
        }
        return active;
    }

    public Instant expirationDate() {
        return expirationDate;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }

    public boolean isExpired() {
        return expirationDate != null && Instant.now().isAfter(expirationDate);
    }

    public void deactivate() {
        this.active = false;
        this.updatedAt = Instant.now();
    }
}
