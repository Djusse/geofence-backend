package com.yowyob.geofence.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import org.locationtech.jts.geom.Geometry;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "alerts")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class AlertEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "object_id", nullable = false)
    private ObjectInstanceEntity objectInstance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parameter_id", nullable = false)
    private ParameterEntity parameter;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rule_id", nullable = false)
    private AlertRuleEntity alertRule;

    @Column(nullable = false, columnDefinition = "text")
    private String message;

    @Column(name = "triggering_value_numeric")
    private Double triggeringValueNumeric;

    @Column(name = "triggering_value_text")
    private String triggeringValueText;

    @Column(name = "triggering_value_geom", columnDefinition = "geometry(Geometry, 4326)")
    private Geometry triggeringValueGeom;

    @Column(name = "triggered_at", nullable = false)
    private OffsetDateTime triggeredAt;

    @PrePersist
    protected void onCreate() {
        if (triggeredAt == null) {
            triggeredAt = OffsetDateTime.now();
        }
    }
}
