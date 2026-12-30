package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.ParameterDetails;
import com.yowyob.geofence.domain.port.out.ParameterDetailsPersistencePort;
import jakarta.persistence.EntityManager;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionSynchronizationManager;

import java.util.Collection;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

@Component
public class ParameterDetailsPersistenceAdapter implements ParameterDetailsPersistencePort {

    private final JdbcClient jdbc;
    private final EntityManager entityManager;

    public ParameterDetailsPersistenceAdapter(JdbcClient jdbc, EntityManager entityManager) {
        this.jdbc = jdbc;
        this.entityManager = entityManager;
    }

    @Override
    public void save(UUID parameterId, ParameterDetails details) {
        // Inside a larger transaction the parameter may still be waiting to be inserted by JPA.
        if (TransactionSynchronizationManager.isActualTransactionActive()) {
            entityManager.flush();
        }
        jdbc.sql("UPDATE object_parameters SET unit = :unit, mobile_sensor_id = :sensor WHERE id = :id")
                .param("unit", details.unit()).param("sensor", details.sensorId()).param("id", parameterId)
                .update();
    }

    @Override
    public Map<UUID, ParameterDetails> findAll(Collection<UUID> parameterIds) {
        Map<UUID, ParameterDetails> result = new HashMap<>();
        if (parameterIds.isEmpty()) {
            return result;
        }
        jdbc.sql("""
                        SELECT id, unit, mobile_sensor_id FROM object_parameters
                        WHERE id IN (:ids) AND (unit IS NOT NULL OR mobile_sensor_id IS NOT NULL)
                        """)
                .param("ids", parameterIds)
                .query((rs, row) -> result.put(rs.getObject("id", UUID.class),
                        new ParameterDetails(rs.getString("unit"), rs.getString("mobile_sensor_id"))))
                .list();
        return result;
    }
}
