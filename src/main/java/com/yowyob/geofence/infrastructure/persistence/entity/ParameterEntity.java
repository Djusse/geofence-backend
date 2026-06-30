package com.yowyob.geofence.infrastructure.persistence.entity;

import jakarta.persistence.*;
import lombok.*;
import java.time.OffsetDateTime;
import java.util.UUID;

@Entity
@Table(name = "parameters", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"object_id", "parameter_type_template_id"})
})
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ParameterEntity {

    @Id
    @GeneratedValue(strategy = GenerationType.AUTO)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "object_id", nullable = false)
    private ObjectInstanceEntity objectInstance;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "parameter_type_template_id", nullable = false)
    private ParameterTypeTemplateEntity parameterTemplate;

    @Column(nullable = false, length = 100)
    private String name;

    @Column(nullable = false, length = 20)
    private String type; // 'NUMERIC', 'GEOSPATIAL', 'STRING'

    @Column(length = 20)
    private String unit;

    @Column(name = "created_at", nullable = false, updatable = false)
    private OffsetDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        createdAt = OffsetDateTime.now();
    }
}
