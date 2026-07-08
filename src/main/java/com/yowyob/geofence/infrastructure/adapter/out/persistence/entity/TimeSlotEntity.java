package com.yowyob.geofence.infrastructure.adapter.out.persistence.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

import java.math.BigDecimal;
import java.time.LocalTime;
import java.util.UUID;

/**
 * JPA entity for a single time slot of a dynamic threshold rule.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Entity
@Table(name = "time_slots")
public class TimeSlotEntity {

    @Id
    @Column(name = "id", nullable = false, updatable = false)
    private UUID id;

    @Column(name = "start_time", nullable = false)
    private LocalTime startTime;

    @Column(name = "end_time", nullable = false)
    private LocalTime endTime;

    @Column(name = "min_threshold")
    private BigDecimal minThreshold;

    @Column(name = "max_threshold")
    private BigDecimal maxThreshold;

    @Column(name = "alert_if_below", nullable = false)
    private boolean alertIfBelow;

    @Column(name = "alert_if_above", nullable = false)
    private boolean alertIfAbove;

    public TimeSlotEntity() {
    }

    public TimeSlotEntity(
            UUID id, LocalTime startTime, LocalTime endTime,
            BigDecimal minThreshold, BigDecimal maxThreshold, boolean alertIfBelow, boolean alertIfAbove
    ) {
        this.id = id;
        this.startTime = startTime;
        this.endTime = endTime;
        this.minThreshold = minThreshold;
        this.maxThreshold = maxThreshold;
        this.alertIfBelow = alertIfBelow;
        this.alertIfAbove = alertIfAbove;
    }

    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    public LocalTime getStartTime() { return startTime; }
    public void setStartTime(LocalTime startTime) { this.startTime = startTime; }
    public LocalTime getEndTime() { return endTime; }
    public void setEndTime(LocalTime endTime) { this.endTime = endTime; }
    public BigDecimal getMinThreshold() { return minThreshold; }
    public void setMinThreshold(BigDecimal minThreshold) { this.minThreshold = minThreshold; }
    public BigDecimal getMaxThreshold() { return maxThreshold; }
    public void setMaxThreshold(BigDecimal maxThreshold) { this.maxThreshold = maxThreshold; }
    public boolean isAlertIfBelow() { return alertIfBelow; }
    public void setAlertIfBelow(boolean alertIfBelow) { this.alertIfBelow = alertIfBelow; }
    public boolean isAlertIfAbove() { return alertIfAbove; }
    public void setAlertIfAbove(boolean alertIfAbove) { this.alertIfAbove = alertIfAbove; }
}
