package com.yowyob.geofence.application.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Counts authenticated {@code /v1} API calls per caller and per UTC day.
 *
 * <p>P10 of the FleetMan report: {@code appelsApiAujourdhui} was hard-coded to {@code 0} in
 * {@link V1AbonnementService} because no counter existed anywhere in the code base. The counter
 * is intentionally kept in memory: it is a display-only usage indicator, and writing a database
 * row on every API call would penalise the ingestion hot path more than the indicator is worth.
 * Counts are reset at UTC midnight and survive only for the current day, which matches the
 * "aujourd'hui" semantics of the field.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-12-10
 */
@Service
public class ApiUsageCounter {

    private static final Logger log = LoggerFactory.getLogger(ApiUsageCounter.class);

    private final Map<String, AtomicLong> counters = new ConcurrentHashMap<>();

    /**
     * Records one API call for the given caller. Unknown callers (API-key flows without a user)
     * are ignored rather than attributed to a random owner.
     */
    public void record(UUID user_id) {
        if (user_id == null) {
            return;
        }
        counters.computeIfAbsent(key(user_id), ignored -> new AtomicLong()).incrementAndGet();
    }

    /**
     * Returns the number of API calls recorded today (UTC) for the given caller.
     */
    public long countToday(UUID user_id) {
        if (user_id == null) {
            return 0L;
        }
        AtomicLong counter = counters.get(key(user_id));
        return counter == null ? 0L : counter.get();
    }

    private static String key(UUID user_id) {
        return LocalDate.now(ZoneOffset.UTC) + "|" + user_id;
    }

    /**
     * Drops yesterday's counters shortly after UTC midnight so the map cannot grow unbounded.
     */
    @Scheduled(cron = "0 5 0 * * *")
    public void evictPreviousDays() {
        String today_prefix = LocalDate.now(ZoneOffset.UTC) + "|";
        int before = counters.size();
        counters.keySet().removeIf(key -> !key.startsWith(today_prefix));
        int removed = before - counters.size();
        if (removed > 0) {
            log.debug("Evicted {} stale API usage counters", removed);
        }
    }
}
