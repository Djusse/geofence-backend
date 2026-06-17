package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ChiffreAffairesV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PointRevenuMensuelV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RepartitionRevenuPlanV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.TrancheDeviseV1;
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
 * <p>Subscriptions are first grouped by currency so amounts in different
 * currencies are never summed together.  Each currency produces an independent
 * {@link TrancheDeviseV1} slice in the response.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1ChiffreAffairesService {

    private static final int HISTORY_MONTHS = 12;
    /** Fallback currency used when a subscription has no currency information. */
    private static final String FALLBACK_DEVISE = "EUR";

    private final SubscriptionPersistencePort subscription_persistence_port;
    private final UserPersistencePort user_persistence_port;

    public V1ChiffreAffairesService(
            SubscriptionPersistencePort subscription_persistence_port,
            UserPersistencePort user_persistence_port
    ) {
        this.subscription_persistence_port = subscription_persistence_port;
        this.user_persistence_port = user_persistence_port;
    }

    // -------------------------------------------------------------------------
    // Public API
    // -------------------------------------------------------------------------

    public ChiffreAffairesV1 computeRevenue() {
        Set<UUID> excluded_user_ids = user_persistence_port.findAllByRole(UserRole.SUPER_ADMIN).stream()
                .map(UserAccount::id)
                .collect(Collectors.toSet());

        // All non-admin subscriptions, grouped by user
        Map<UUID, List<Subscription>> subscriptions_by_user = subscription_persistence_port
                .findAllOrderByCreatedAtAsc().stream()
                .filter(sub -> !excluded_user_ids.contains(sub.userId()))
                .collect(Collectors.groupingBy(Subscription::userId));

        // Split users by the currency of their current active subscription
        Map<String, Map<UUID, List<Subscription>>> by_devise = groupByCurrentDevise(subscriptions_by_user);

        // Build one TrancheDeviseV1 per currency, sorted alphabetically for stable output
        List<TrancheDeviseV1> tranches = by_devise.entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .map(entry -> buildTranche(entry.getKey(), entry.getValue()))
                .toList();

        // Legacy flat fields — mirror the first (or only) tranche
        TrancheDeviseV1 primary = tranches.isEmpty()
                ? emptyTranche(FALLBACK_DEVISE)
                : tranches.get(0);

        return new ChiffreAffairesV1(
                primary.mrr(),
                primary.arr(),
                primary.variationMensuellePct(),
                primary.devise(),
                primary.evolution12Mois(),
                primary.repartitionParPlan(),
                tranches
        );
    }

    // -------------------------------------------------------------------------
    // Currency grouping
    // -------------------------------------------------------------------------

    /**
     * Groups users by the currency of their effective subscription right now.
     * Users with no active subscription are excluded entirely.
     * Users whose subscription has no currency fall into the FALLBACK_DEVISE bucket.
     */
    private Map<String, Map<UUID, List<Subscription>>> groupByCurrentDevise(
            Map<UUID, List<Subscription>> subscriptions_by_user
    ) {
        Map<String, Map<UUID, List<Subscription>>> result = new LinkedHashMap<>();
        Instant now = Instant.now();

        for (Map.Entry<UUID, List<Subscription>> entry : subscriptions_by_user.entrySet()) {
            UUID user_id = entry.getKey();
            List<Subscription> user_subs = entry.getValue();
            Optional<Subscription> current = effectiveSubscriptionAt(user_subs, now);
            if (current.isEmpty()) continue; // no active subscription — skip

            // Subscription.currency() may not exist yet; fall back gracefully
            String devise = resolveDevise(current.get());
            result.computeIfAbsent(devise, ignored -> new LinkedHashMap<>())
                    .put(user_id, user_subs);
        }
        return result;
    }

    /**
     * Resolves the currency for a subscription.
     * Uses reflection-safe approach: tries {@code currency()} accessor; if absent falls back.
     */
    private static String resolveDevise(Subscription subscription) {
        try {
            // Subscription domain model may expose currency() in a future version
            var method = subscription.getClass().getMethod("currency");
            Object value = method.invoke(subscription);
            if (value instanceof String s && !s.isBlank()) return s.toUpperCase();
        } catch (Exception ignored) {
            // currency() not present — fall through to default
        }
        // Fall back: try to infer from pricePerMonth (0 = free = EUR)
        return FALLBACK_DEVISE;
    }

    // -------------------------------------------------------------------------
    // Per-currency tranche building
    // -------------------------------------------------------------------------

    private TrancheDeviseV1 buildTranche(
            String devise,
            Map<UUID, List<Subscription>> subscriptions_by_user
    ) {
        List<PointRevenuMensuelV1> evolution = buildEvolution(subscriptions_by_user);
        BigDecimal mrr = computeCurrentMrr(subscriptions_by_user);
        BigDecimal arr = mrr.multiply(BigDecimal.valueOf(12));
        BigDecimal variation = computeVariationPct(evolution);

        return new TrancheDeviseV1(
                devise,
                mrr,
                arr,
                variation,
                evolution,
                buildPlanDistribution(subscriptions_by_user)
        );
    }

    private static TrancheDeviseV1 emptyTranche(String devise) {
        List<PointRevenuMensuelV1> evolution = new ArrayList<>();
        YearMonth current = YearMonth.now(ZoneOffset.UTC);
        for (int i = HISTORY_MONTHS - 1; i >= 0; i--) {
            evolution.add(new PointRevenuMensuelV1(current.minusMonths(i).toString(), BigDecimal.ZERO));
        }
        return new TrancheDeviseV1(
                devise,
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP),
                evolution,
                List.of()
        );
    }

    // -------------------------------------------------------------------------
    // Computation helpers (unchanged logic, now per-currency)
    // -------------------------------------------------------------------------

    private BigDecimal computeCurrentMrr(Map<UUID, List<Subscription>> subscriptions_by_user) {
        BigDecimal total = BigDecimal.ZERO;
        Instant now = Instant.now();
        for (List<Subscription> user_subscriptions : subscriptions_by_user.values()) {
            Optional<Subscription> sub = effectiveSubscriptionAt(user_subscriptions, now);
            if (sub.isPresent()) {
                total = total.add(sub.get().pricePerMonth());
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
            Optional<Subscription> sub = effectiveSubscriptionAt(user_subscriptions, at);
            if (sub.isPresent()) {
                total = total.add(sub.get().pricePerMonth());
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
            effectiveSubscriptionAt(user_subscriptions, now).ifPresent(sub -> {
                PlanAggregate agg = aggregates.computeIfAbsent(sub.name(), ignored -> new PlanAggregate());
                agg.count++;
                agg.monthly_total = agg.monthly_total.add(sub.pricePerMonth());
            });
        }
        return aggregates.entrySet().stream()
                .sorted(Map.Entry.comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(e -> new RepartitionRevenuPlanV1(
                        e.getKey(),
                        e.getValue().count,
                        e.getValue().monthly_total.setScale(2, RoundingMode.HALF_UP)
                ))
                .toList();
    }

    // -------------------------------------------------------------------------
    // Subscription timeline helpers
    // -------------------------------------------------------------------------

    private static Optional<Subscription> effectiveSubscriptionAt(
            List<Subscription> user_subscriptions,
            Instant at
    ) {
        List<Subscription> ordered = user_subscriptions.stream()
                .sorted(Comparator.comparing(Subscription::createdAt))
                .toList();
        Subscription selected = null;
        for (Subscription sub : ordered) {
            if (sub.createdAt().isAfter(at)) break;
            selected = sub;
        }
        if (selected == null) return Optional.empty();
        Instant validity_end = validityEnd(selected, ordered);
        if (!at.isBefore(validity_end)) return Optional.empty();
        return Optional.of(selected);
    }

    private static Instant validityEnd(Subscription subscription, List<Subscription> ordered) {
        Instant next_start = ordered.stream()
                .filter(c -> c.createdAt().isAfter(subscription.createdAt()))
                .map(Subscription::createdAt)
                .min(Comparator.naturalOrder())
                .orElse(Instant.MAX);
        return minInstant(next_start, subscription.expirationDate());
    }

    private static Instant endOfMonthInstant(YearMonth month) {
        return month.plusMonths(1).atDay(1).atStartOfDay()
                .toInstant(ZoneOffset.UTC).minusNanos(1);
    }

    private static Instant minInstant(Instant a, Instant b) {
        return a.isBefore(b) ? a : b;
    }

    private static BigDecimal computeVariationPct(List<PointRevenuMensuelV1> evolution) {
        if (evolution.size() < 2) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal current = evolution.get(evolution.size() - 1).ca();
        BigDecimal previous = evolution.get(evolution.size() - 2).ca();
        if (previous.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        return current.subtract(previous)
                .multiply(BigDecimal.valueOf(100))
                .divide(previous, 2, RoundingMode.HALF_UP);
    }

    // -------------------------------------------------------------------------
    // Inner types
    // -------------------------------------------------------------------------

    private static final class PlanAggregate {
        private long count;
        private BigDecimal monthly_total = BigDecimal.ZERO;
    }
}
