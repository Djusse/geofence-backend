package com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper;

import com.yowyob.geofence.domain.model.DynamicThresholdRule;
import com.yowyob.geofence.domain.model.SimpleThresholdRule;
import com.yowyob.geofence.domain.model.TimeSlot;
import com.yowyob.geofence.domain.model.TrendRule;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.DynamicThresholdRuleEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SimpleThresholdRuleEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.TimeSlotEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.TrendRuleEntity;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Mapper between numeric rule domain models and JPA entities.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-03
 */
@Component
public class NumericRulePersistenceMapper {

    public SimpleThresholdRuleEntity toEntity(SimpleThresholdRule d) {
        return new SimpleThresholdRuleEntity(
                d.id(), d.numericParameterId(), d.minThreshold(), d.maxThreshold(),
                d.alertIfBelow(), d.alertIfAbove(), d.createdAt(), d.updatedAt()
        );
    }

    public SimpleThresholdRule toDomain(SimpleThresholdRuleEntity e) {
        return new SimpleThresholdRule(
                e.getId(), e.getNumericParameterId(), e.getMinThreshold(), e.getMaxThreshold(),
                e.isAlertIfBelow(), e.isAlertIfAbove(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    public TrendRuleEntity toEntity(TrendRule d) {
        return new TrendRuleEntity(
                d.id(), d.numericParameterId(), d.trendType(), d.percentage(),
                d.durationMinutes(), d.createdAt(), d.updatedAt()
        );
    }

    public TrendRule toDomain(TrendRuleEntity e) {
        return new TrendRule(
                e.getId(), e.getNumericParameterId(), e.getTrendType(), e.getPercentage(),
                e.getDurationMinutes(), e.getCreatedAt(), e.getUpdatedAt()
        );
    }

    public DynamicThresholdRuleEntity toEntity(DynamicThresholdRule d) {
        List<TimeSlotEntity> slots = d.timeSlots().stream()
                .map(s -> new TimeSlotEntity(
                        s.id(), s.startTime(), s.endTime(),
                        s.minThreshold(), s.maxThreshold(), s.alertIfBelow(), s.alertIfAbove()
                ))
                .toList();
        return new DynamicThresholdRuleEntity(
                d.id(), d.numericParameterId(), d.createdAt(), d.updatedAt(),
                new java.util.ArrayList<>(slots)
        );
    }

    public DynamicThresholdRule toDomain(DynamicThresholdRuleEntity e) {
        List<TimeSlot> slots = e.getTimeSlots().stream()
                .map(s -> new TimeSlot(
                        s.getId(), s.getStartTime(), s.getEndTime(),
                        s.getMinThreshold(), s.getMaxThreshold(), s.isAlertIfBelow(), s.isAlertIfAbove()
                ))
                .toList();
        return new DynamicThresholdRule(
                e.getId(), e.getNumericParameterId(), slots, e.getCreatedAt(), e.getUpdatedAt()
        );
    }
}
