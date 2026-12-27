package com.yowyob.geofence.infrastructure.adapter.out.persistence.repository;

import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.entity.SubscriptionEntity;
import com.yowyob.geofence.infrastructure.adapter.out.persistence.mapper.SubscriptionPersistenceMapper;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Persistence adapter implementing SubscriptionPersistencePort.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class SubscriptionPersistenceAdapter implements SubscriptionPersistencePort {

    private final SubscriptionJpaRepository repository;

    public SubscriptionPersistenceAdapter(SubscriptionJpaRepository repository) {
        this.repository = repository;
    }

    @Override
    public Subscription save(Subscription subscription) {
        SubscriptionEntity entity = SubscriptionPersistenceMapper.toEntity(subscription);
        SubscriptionEntity saved = repository.save(entity);
        return SubscriptionPersistenceMapper.toDomain(saved);
    }

    @Override
    public Optional<Subscription> findActiveByUserId(UUID userId) {
        return repository.findFirstByUserIdAndActiveTrueOrderByCreatedAtDesc(userId)
                .map(SubscriptionPersistenceMapper::toDomain);
    }

    @Override
    public List<Subscription> findAllByUserId(UUID userId) {
        return repository.findAllByUserId(userId).stream()
                .map(SubscriptionPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Subscription> findAllActive() {
        return repository.findAllByActiveTrue().stream()
                .map(SubscriptionPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }

    @Override
    public List<Subscription> findAllOrderByCreatedAtAsc() {
        return repository.findAllByOrderByCreatedAtAsc().stream()
                .map(SubscriptionPersistenceMapper::toDomain)
                .collect(Collectors.toList());
    }
}
