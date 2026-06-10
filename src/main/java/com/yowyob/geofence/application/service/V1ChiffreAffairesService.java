package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ChiffreAffairesV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PointRevenuMensuelV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RepartitionRevenuPlanV1;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Computes SuperAdmin revenue from persisted subscription billing data.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1ChiffreAffairesService {

    private static final int HISTORY_MONTHS = 12;
    private static final String DEVISE = "EUR";

    private final SubscriptionPersistencePort subscription_persistence_port;
    private final UserPersistencePort user_persistence_port;

    public V1ChiffreAffairesService(
            SubscriptionPersistencePort subscription_persistence_port,
            UserPersistencePort user_persistence_port
    ) {
        this.subscription_persistence_port = subscription_persistence_port;
        this.user_persistence_port = user_persistence_port;
    }

    public ChiffreAffairesV1 computeRevenue() {
        Set<UUID> excluded_user_ids = user_persistence_port.findAllByRole(UserRole.SUPER_ADMIN).stream()
                .map(UserAccount::id)
                .collect(Collectors.toSet());
        Map<UUID, List<Subscription>> subscriptions_by_user = subscription_persistence_port
                .findAllOrderByCreatedAtAsc().stream()
                .filter(subscription -> !excluded_user_ids.contains(subscription.userId()))
                .collect(Collectors.groupingBy(Subscription::userId));

        List<PointRevenuMensuelV1> evolution = buildEvolution(subscriptions_by_user);
        BigDecimal mrr = computeCurrentMrr(subscriptions_by_user);
        BigDecimal arr = mrr.multiply(BigDecimal.valueOf(12));
        BigDecimal variation = computeVariationPct(evolution);

        return new ChiffreAffairesV1(
                mrr,
                arr,
                variation,
                DEVISE,
                evolution,
                buildPlanDistribution(subscriptions_by_user)
        );
    }

    private BigDecimal computeCurrentMrr(Map<UUID, List<Subscription>> subscriptions_by_user) {
        BigDecimal total = BigDecimal.ZERO;
        Instant now = Instant.now();
        for (List<Subscription> user_subscriptions : subscriptions_by_user.values()) {
            Optional<Subscription> subOpt = effectiveSubscriptionAt(user_subscriptions, now);
            if (subOpt.isPresent()) {
                total = total.add(subOpt.get().pricePerMonth());
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private List<PointRevenuMensuelV1> buildEvolution(Map<UUID, List<Subscription>> subscriptions_by_user) {
        YearMonth current = YearMonth.now(ZoneOffset.UTC);
        List<PointRevenuMensuelV1> points = new ArrayList<>(HISTORY_MONTHS);
        for (int offset = HISTORY_MONTHS - 1; offset >= 0; offset--) {
            YearMonth month = current.minusMonths(offset);
            Instant snapshot = endOfMonthInstant(month);
            BigDecimal ca = computeMrrAt(subscriptions_by_user, snapshot);
            points.add(new PointRevenuMensuelV1(month.toString(), ca));
        }
        return points;
    }

    private BigDecimal computeMrrAt(Map<UUID, List<Subscription>> subscriptions_by_user, Instant at) {
        BigDecimal total = BigDecimal.ZERO;
        for (List<Subscription> user_subscriptions : subscriptions_by_user.values()) {
            Optional<Subscription> subOpt = effectiveSubscriptionAt(user_subscriptions, at);
            if (subOpt.isPresent()) {
                total = total.add(subOpt.get().pricePerMonth());
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private List<RepartitionRevenuPlanV1> buildPlanDistribution(
            Map<UUID, List<Subscription>> subscriptions_by_user
    ) {
        Map<String, PlanAggregate> aggregates = new LinkedHashMap<>();
        Instant now = Instant.now();
        for (List<Subscription> user_subscriptions : subscriptions_by_user.values()) {
            effectiveSubscriptionAt(user_subscriptions, now).ifPresent(subscription -> {
                PlanAggregate aggregate = aggregates.computeIfAbsent(
                        subscription.name(),
                        ignored -> new PlanAggregate()
                );
                aggregate.count++;
                aggregate.monthly_total = aggregate.monthly_total.add(subscription.pricePerMonth());
            });
        }
        return aggregates.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(entry -> new RepartitionRevenuPlanV1(
                        entry.getKey(),
                        entry.getValue().count,
                        entry.getValue().monthly_total.setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();
    }

    private static Optional<Subscription> effectiveSubscriptionAt(
            List<Subscription> user_subscriptions,
            Instant at
    ) {
        List<Subscription> ordered = user_subscriptions.stream()
                .sorted(Comparator.comparing(Subscription::createdAt))
                .toList();
        Subscription selected = null;
        for (Subscription subscription : ordered) {
            if (subscription.createdAt().isAfter(at)) {
                break;
            }
            selected = subscription;
        }
        if (selected == null) {
            return Optional.empty();
        }
        Instant validity_end = validityEnd(selected, ordered);
        if (!at.isBefore(validity_end)) {
            return Optional.empty();
        }
        return Optional.of(selected);
    }

    private static Instant validityEnd(Subscription subscription, List<Subscription> ordered) {
        Instant next_start = ordered.stream()
                .filter(candidate -> candidate.createdAt().isAfter(subscription.createdAt()))
                .map(Subscription::createdAt)
                .min(Comparator.naturalOrder())
                .orElse(Instant.MAX);
        Instant expiration = subscription.expirationDate();
        return minInstant(next_start, expiration);
    }

    private static Instant endOfMonthInstant(YearMonth month) {
        return month.plusMonths(1)
                .atDay(1)
                .atStartOfDay()
                .toInstant(ZoneOffset.UTC)
                .minusNanos(1);
    }

    private static Instant minInstant(Instant left, Instant right) {
        return left.isBefore(right) ? left : right;
    }

    private static BigDecimal computeVariationPct(List<PointRevenuMensuelV1> evolution) {
        if (evolution.size() < 2) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        BigDecimal current = evolution.get(evolution.size() - 1).ca();
        BigDecimal previous = evolution.get(evolution.size() - 2).ca();
        if (previous.compareTo(BigDecimal.ZERO) <= 0) {
            return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        }
        return current.subtract(previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(previous, 2, RoundingMode.HALF_UP);
    }

    private static final class PlanAggregate {
        private long count;
        private BigDecimal monthly_total = BigDecimal.ZERO;
    }
}
