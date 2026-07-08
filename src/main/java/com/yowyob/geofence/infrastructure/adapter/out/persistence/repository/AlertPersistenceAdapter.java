package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.Alert;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.AlertStatus;
import com.yowyob.geofence.domain.port.out.AlertPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.AlertEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.AlertPersistenceMapper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Persistence adapter for alerts. Uses JPA Specifications so only the supplied filter
 * criteria become SQL predicates (avoids untyped null bind parameters on PostgreSQL).
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Component
public class AlertPersistenceAdapter implements AlertPersistencePort {

    private final AlertJpaRepository repository;
    private final AlertPersistenceMapper mapper;

    public AlertPersistenceAdapter(AlertJpaRepository repository, AlertPersistenceMapper mapper) {
        this.repository = repository;
        this.mapper = mapper;
    }

    @Override
    public Alert save(Alert alert) {
        return mapper.toDomain(repository.save(mapper.toEntity(alert)));
    }

    @Override
    public Optional<Alert> findById(UUID id) {
        return repository.findById(id).map(mapper::toDomain);
    }

    @Override
    public List<Alert> findByFilter(AlertFilter filter, int page, int size) {
        PageRequest pageable = PageRequest.of(
                Math.max(page, 0),
                size <= 0 ? 20 : size,
                Sort.by(Sort.Direction.DESC, "createdAt")
        );
        return repository.findAll(toSpecification(filter), pageable)
                .map(mapper::toDomain)
                .getContent();
    }

    @Override
    public long countByFilter(AlertFilter filter) {
        return repository.count(toSpecification(filter));
    }

    @Override
    public long countByFilterAndStatus(AlertFilter filter, AlertStatus status) {
        AlertFilter withStatus = new AlertFilter(
                filter.platformId(), filter.ownerUserId(), filter.ownerType(), filter.objectId(),
                filter.parameterId(), status, filter.ruleType(), filter.severity(),
                filter.channel(), filter.from(), filter.to()
        );
        return repository.count(toSpecification(withStatus));
    }

    @Override
    public void deleteById(UUID id) {
        repository.deleteById(id);
    }

    @Override
    public void deleteAllByParameterId(UUID parameterId) {
        repository.deleteAllByParameterId(parameterId);
    }

    private Specification<AlertEntity> toSpecification(AlertFilter f) {
        AlertFilter filter = f == null ? AlertFilter.empty() : f;
        return (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            if (filter.platformId() != null) {
                predicates.add(cb.equal(root.get("platformId"), filter.platformId()));
            }
            if (filter.ownerUserId() != null) {
                predicates.add(cb.equal(root.get("ownerUserId"), filter.ownerUserId()));
            }
            if (filter.ownerType() != null) {
                predicates.add(cb.equal(root.get("ownerType"), filter.ownerType()));
            }
            if (filter.objectId() != null) {
                predicates.add(cb.equal(root.get("objectId"), filter.objectId()));
            }
            if (filter.parameterId() != null) {
                predicates.add(cb.equal(root.get("parameterId"), filter.parameterId()));
            }
            if (filter.status() != null) {
                predicates.add(cb.equal(root.get("status"), filter.status()));
            }
            if (filter.ruleType() != null) {
                predicates.add(cb.equal(root.get("ruleType"), filter.ruleType()));
            }
            if (filter.severity() != null) {
                predicates.add(cb.equal(root.get("severity"), filter.severity()));
            }
            if (filter.channel() != null) {
                predicates.add(cb.equal(root.get("notificationChannel"), filter.channel()));
            }
            if (filter.from() != null) {
                predicates.add(cb.greaterThanOrEqualTo(root.get("createdAt"), filter.from()));
            }
            if (filter.to() != null) {
                predicates.add(cb.lessThanOrEqualTo(root.get("createdAt"), filter.to()));
            }
            return cb.and(predicates.toArray(new Predicate[0]));
        };
    }
}
