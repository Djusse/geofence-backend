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
import java.util.TreeSet;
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

        // One slice per currency: amounts in different currencies are never added together.
        // The currency with the most paying subscribers comes first (amounts are not comparable).
        List<TrancheDeviseV1> tranches = currenciesInUse(subscriptions_by_user).stream()
                .map(devise -> buildTranche(devise, subscriptions_by_user))
                .sorted(Comparator.comparingLong(V1ChiffreAffairesService::payingSubscribers).reversed()
                        .thenComparing(TrancheDeviseV1::devise))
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
    // Currencies
    // -------------------------------------------------------------------------

    /** Currencies of the current subscriptions, plus those that earned something over the history period. */
    private static Set<String> currenciesInUse(Map<UUID, List<Subscription>> subscriptions_by_user) {
        Instant now = Instant.now();
        Instant history_start = YearMonth.now(ZoneOffset.UTC).minusMonths(HISTORY_MONTHS - 1L)
                .atDay(1).atStartOfDay().toInstant(ZoneOffset.UTC);
        Set<String> currencies = new TreeSet<>();
        for (List<Subscription> user_subscriptions : subscriptions_by_user.values()) {
            effectiveSubscriptionAt(user_subscriptions, now).ifPresent(sub -> currencies.add(currencyOf(sub)));
            user_subscriptions.stream()
                    .filter(sub -> sub.pricePerMonth().signum() > 0 && sub.expirationDate().isAfter(history_start))
                    .forEach(sub -> currencies.add(currencyOf(sub)));
        }
        return currencies;
    }

    private static String currencyOf(Subscription subscription) {
        String currency = subscription.currency();
        if (currency == null) return FALLBACK_DEVISE;
        // Both CFA francs share the same parity and are displayed as one currency.
        return currency.equals("XAF") || currency.equals("XOF") ? "FCFA" : currency;
    }

    /** Subscription of this currency in force at the given time. */
    private static Optional<Subscription> effectiveSubscriptionAt(
            List<Subscription> user_subscriptions, Instant at, String devise
    ) {
        return effectiveSubscriptionAt(user_subscriptions, at).filter(sub -> currencyOf(sub).equals(devise));
    }

    private static long payingSubscribers(TrancheDeviseV1 tranche) {
        return tranche.repartitionParPlan().stream()
                .filter(plan -> plan.montantMensuel().signum() > 0)
                .mapToLong(RepartitionRevenuPlanV1::abonnementsActifs)
                .sum();
    }

    // -------------------------------------------------------------------------
    // Per-currency tranche building
    // -------------------------------------------------------------------------

    private TrancheDeviseV1 buildTranche(
            String devise,
            Map<UUID, List<Subscription>> subscriptions_by_user
    ) {
        List<PointRevenuMensuelV1> evolution = buildEvolution(subscriptions_by_user, devise);
        BigDecimal mrr = computeMrrAt(subscriptions_by_user, Instant.now(), devise);
        BigDecimal arr = mrr.multiply(BigDecimal.valueOf(12));
        BigDecimal variation = computeVariationPct(evolution);

        return new TrancheDeviseV1(
                devise,
                mrr,
                arr,
                variation,
                evolution,
                buildPlanDistribution(subscriptions_by_user, devise)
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
    // Computation helpers
    // -------------------------------------------------------------------------

    private List<PointRevenuMensuelV1> buildEvolution(Map<UUID, List<Subscription>> subscriptions_by_user, String devise) {
        YearMonth current = YearMonth.now(ZoneOffset.UTC);
        List<PointRevenuMensuelV1> points = new ArrayList<>(HISTORY_MONTHS);
        for (int offset = HISTORY_MONTHS - 1; offset >= 0; offset--) {
            YearMonth month = current.minusMonths(offset);
            Instant snapshot = endOfMonthInstant(month);
            BigDecimal ca = computeMrrAt(subscriptions_by_user, snapshot, devise);
            points.add(new PointRevenuMensuelV1(month.toString(), ca));
        }
        return points;
    }

    private BigDecimal computeMrrAt(Map<UUID, List<Subscription>> subscriptions_by_user, Instant at, String devise) {
        BigDecimal total = BigDecimal.ZERO;
        for (List<Subscription> user_subscriptions : subscriptions_by_user.values()) {
            Optional<Subscription> sub = effectiveSubscriptionAt(user_subscriptions, at, devise);
            if (sub.isPresent()) {
                total = total.add(sub.get().pricePerMonth());
            }
        }
        return total.setScale(2, RoundingMode.HALF_UP);
    }

    private List<RepartitionRevenuPlanV1> buildPlanDistribution(
            Map<UUID, List<Subscription>> subscriptions_by_user,
            String devise
    ) {
        Map<String, PlanAggregate> aggregates = new LinkedHashMap<>();
        Instant now = Instant.now();
        for (List<Subscription> user_subscriptions : subscriptions_by_user.values()) {
            effectiveSubscriptionAt(user_subscriptions, now, devise).ifPresent(sub -> {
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
