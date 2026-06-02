package com.yowyob.geofence.domain.model;

import java.math.BigDecimal;
import java.time.Instant;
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
    private final String name;
    private final BigDecimal pricePerMonth;
    private boolean active;
    private final Instant expirationDate;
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

    public UUID id() {
        return id;
    }

    public UUID userId() {
        return userId;
    }

    public String name() {
        return name;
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
