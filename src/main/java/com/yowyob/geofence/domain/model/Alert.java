package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * A persisted, consumable alert raised when an incoming measurement violated a rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
public final class Alert {

    private final UUID id;
    private final UUID objectId;
    private final UUID externalIdentifier;
    private final UUID parameterId;
    private final String parameterName;
    private final ParameterType parameterType;
    private final UUID platformId;
    private final UUID ownerUserId;
    private final UserRole ownerType;
    private final RuleType ruleType;
    private final Severity severity;
    private final String triggeringValue;
    private final String message;
    private AlertStatus status;
    private NotificationChannel notificationChannel;
    private NotificationStatus notificationStatus;
    private int deliveryAttempts;
    private final Instant createdAt;
    private Instant readAt;
    private Instant notifiedAt;
    private final String externalUserId;

    public Alert(
            UUID id,
            UUID objectId,
            UUID externalIdentifier,
            UUID parameterId,
            String parameterName,
            ParameterType parameterType,
            UUID platformId,
            UUID ownerUserId,
            UserRole ownerType,
            RuleType ruleType,
            Severity severity,
            String triggeringValue,
            String message,
            AlertStatus status,
            NotificationChannel notificationChannel,
            NotificationStatus notificationStatus,
            int deliveryAttempts,
            Instant createdAt,
            Instant readAt,
            Instant notifiedAt
    ) {
        this(id, objectId, externalIdentifier, parameterId, parameterName, parameterType, platformId, ownerUserId, ownerType, ruleType, severity, triggeringValue, message, status, notificationChannel, notificationStatus, deliveryAttempts, createdAt, readAt, notifiedAt, null);
    }

    public Alert(
            UUID id,
            UUID objectId,
            UUID externalIdentifier,
            UUID parameterId,
            String parameterName,
            ParameterType parameterType,
            UUID platformId,
            UUID ownerUserId,
            UserRole ownerType,
            RuleType ruleType,
            Severity severity,
            String triggeringValue,
            String message,
            AlertStatus status,
            NotificationChannel notificationChannel,
            NotificationStatus notificationStatus,
            int deliveryAttempts,
            Instant createdAt,
            Instant readAt,
            Instant notifiedAt,
            String externalUserId
    ) {
        if (id == null) {
            throw new IllegalArgumentException("Alert ID cannot be null");
        }
        if (objectId == null) {
            throw new IllegalArgumentException("Object ID cannot be null");
        }
        if (parameterId == null) {
            throw new IllegalArgumentException("Parameter ID cannot be null");
        }
        if (ruleType == null) {
            throw new IllegalArgumentException("Rule type cannot be null");
        }
        if (message == null || message.isBlank()) {
            throw new IllegalArgumentException("Alert message cannot be blank");
        }
        this.id = id;
        this.objectId = objectId;
        this.externalIdentifier = externalIdentifier;
        this.parameterId = parameterId;
        this.parameterName = parameterName;
        this.parameterType = parameterType;
        this.platformId = platformId;
        this.ownerUserId = ownerUserId;
        this.ownerType = ownerType;
        this.ruleType = ruleType;
        this.severity = severity == null ? Severity.WARNING : severity;
        this.triggeringValue = triggeringValue;
        this.message = message;
        this.status = status == null ? AlertStatus.UNREAD : status;
        this.notificationChannel = notificationChannel == null ? NotificationChannel.NONE : notificationChannel;
        this.notificationStatus = notificationStatus == null ? NotificationStatus.PENDING : notificationStatus;
        this.deliveryAttempts = deliveryAttempts;
        this.createdAt = createdAt;
        this.readAt = readAt;
        this.notifiedAt = notifiedAt;
        this.externalUserId = externalUserId;
    }

    /** Factory for a freshly raised alert (UNREAD, notification PENDING). */
    public static Alert raise(
            UUID objectId,
            UUID externalIdentifier,
            ObjectParameter parameter,
            UUID platformId,
            UUID ownerUserId,
            UserRole ownerType,
            RuleViolation violation
    ) {
        return raise(objectId, externalIdentifier, parameter, platformId, ownerUserId, ownerType, violation, null);
    }

    public static Alert raise(
            UUID objectId,
            UUID externalIdentifier,
            ObjectParameter parameter,
            UUID platformId,
            UUID ownerUserId,
            UserRole ownerType,
            RuleViolation violation,
            String externalUserId
    ) {
        return new Alert(
                UUID.randomUUID(),
                objectId,
                externalIdentifier,
                parameter.id(),
                parameter.name(),
                parameter.parameter_type(),
                platformId,
                ownerUserId,
                ownerType,
                violation.ruleType(),
                violation.severity(),
                violation.triggeringValue(),
                violation.message(),
                AlertStatus.UNREAD,
                NotificationChannel.NONE,
                NotificationStatus.PENDING,
                0,
                Instant.now(),
                null,
                null,
                externalUserId
        );
    }

    public void markRead() {
        if (this.status != AlertStatus.READ) {
            this.status = AlertStatus.READ;
            this.readAt = Instant.now();
        }
    }

    public void markUnread() {
        this.status = AlertStatus.UNREAD;
        this.readAt = null;
    }

    public void markNotified(NotificationChannel channel) {
        this.notificationChannel = channel;
        this.notificationStatus = NotificationStatus.SENT;
        this.notifiedAt = Instant.now();
    }

    public void markNotificationFailed(NotificationChannel channel, int attempts) {
        this.notificationChannel = channel;
        this.notificationStatus = NotificationStatus.FAILED;
        this.deliveryAttempts = attempts;
    }

    public UUID id() { return id; }
    public UUID objectId() { return objectId; }
    public UUID externalIdentifier() { return externalIdentifier; }
    public UUID parameterId() { return parameterId; }
    public String parameterName() { return parameterName; }
    public ParameterType parameterType() { return parameterType; }
    public UUID platformId() { return platformId; }
    public UUID ownerUserId() { return ownerUserId; }
    public UserRole ownerType() { return ownerType; }
    public RuleType ruleType() { return ruleType; }
    public Severity severity() { return severity; }
    public String triggeringValue() { return triggeringValue; }
    public String message() { return message; }
    public AlertStatus status() { return status; }
    public NotificationChannel notificationChannel() { return notificationChannel; }
    public NotificationStatus notificationStatus() { return notificationStatus; }
    public int deliveryAttempts() { return deliveryAttempts; }
    public Instant createdAt() { return createdAt; }
    public Instant readAt() { return readAt; }
    public Instant notifiedAt() { return notifiedAt; }
    public String externalUserId() { return externalUserId; }
}
