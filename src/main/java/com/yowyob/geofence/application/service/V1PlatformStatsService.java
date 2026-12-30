package com.yowyob.geofence.application.service;

import java.util.Set;
import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.ParameterMeasurementPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.SubscriptionPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.CroissanceInscriptionV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RepartitionPlanV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesGlobalesV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesOrganisationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.TendanceJournaliereV1;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Computes organisation and global statistics for {@code /v1} dashboards.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1PlatformStatsService {

    private static final int TREND_DAYS = 30;

    private final PlatformPersistencePort platform_persistence_port;
    private final PlatformObjectPersistencePort object_persistence_port;
    private final DevicePersistencePort device_persistence_port;
    private final UserPersistencePort user_persistence_port;
    private final ManageAlertsUseCase manage_alerts_use_case;
    private final ParameterMeasurementPersistencePort measurement_persistence_port;
    private final SubscriptionPersistencePort subscription_persistence_port;

    public V1PlatformStatsService(
            PlatformPersistencePort platform_persistence_port,
            PlatformObjectPersistencePort object_persistence_port,
            DevicePersistencePort device_persistence_port,
            UserPersistencePort user_persistence_port,
            ManageAlertsUseCase manage_alerts_use_case,
            ParameterMeasurementPersistencePort measurement_persistence_port,
            SubscriptionPersistencePort subscription_persistence_port
    ) {
        this.platform_persistence_port = platform_persistence_port;
        this.object_persistence_port = object_persistence_port;
        this.device_persistence_port = device_persistence_port;
        this.user_persistence_port = user_persistence_port;
        this.manage_alerts_use_case = manage_alerts_use_case;
        this.measurement_persistence_port = measurement_persistence_port;
        this.subscription_persistence_port = subscription_persistence_port;
    }

    public StatistiquesOrganisationV1 computeOrganisationStats(UUID platform_id) {
        List<PlatformObject> objects = object_persistence_port.findAllByPlatformId(platform_id);
        long appareils_actifs = 0;
        long appareils_inactifs = 0;
        for (PlatformObject object : objects) {
            appareils_actifs += device_persistence_port.countByObjectIdAndActive(object.id(), true);
            appareils_inactifs += device_persistence_port.countByObjectIdAndActive(object.id(), false);
        }
        Instant start_of_day = startOfUtcDay(LocalDate.now(ZoneOffset.UTC));
        Instant end_of_day = start_of_day.plusSeconds(86400);
        AlertFilter filter = new AlertFilter(
                platform_id, null, null, null, null, null, null, null, null, start_of_day, end_of_day
        );
        long alertes_aujourdhui = manage_alerts_use_case.summary(filter).total();
        long mesures_aujourdhui = measurement_persistence_port.sumOccurrenceCountByPlatformIdBetween(platform_id, start_of_day, end_of_day);
        return new StatistiquesOrganisationV1(
                1,
                objects.size(),
                mesures_aujourdhui,
                alertes_aujourdhui,
                appareils_actifs,
                appareils_inactifs,
                buildMeasurementTrend7j(platform_id),
                buildAlertTrend7j(platform_id)
        );
    }

    public StatistiquesGlobalesV1 computeGlobalStats() {
        List<Platform> platforms = platform_persistence_port.findAll();
        List<UserAccount> developers = user_persistence_port.findAllByRole(UserRole.DEVELOPER);
        List<UserAccount> individuals = user_persistence_port.findAllByRole(UserRole.INDIVIDUAL);
        long objets = platforms.stream()
                .mapToLong(platform -> object_persistence_port.countByPlatformId(platform.id()))
                .sum();
        // Chaque particulier possède une plateforme technique « Espace personnel » : elle ne compte
        // pas comme une plateforme cliente.
        Set<UUID> developer_ids = developers.stream().map(UserAccount::id).collect(Collectors.toSet());
        Set<UUID> suspended_developers = developers.stream()
                .filter(user -> user.isSuspended() || !user.isActive())
                .map(UserAccount::id)
                .collect(Collectors.toSet());
        List<Platform> business_platforms = platforms.stream()
                .filter(platform -> developer_ids.contains(platform.developer_id()))
                .toList();
        long suspendus = developers.stream().filter(UserAccount::isSuspended).count()
                + individuals.stream().filter(UserAccount::isSuspended).count();

        Instant start_of_day = startOfUtcDay(LocalDate.now(ZoneOffset.UTC));
        Instant end_of_day = start_of_day.plusSeconds(86400);
        AlertFilter alert_filter = new AlertFilter(
                null, null, null, null, null, null, null, null, null, start_of_day, end_of_day
        );
        long alertes_aujourdhui = manage_alerts_use_case.summary(alert_filter).total();
        long mesures_aujourdhui = measurement_persistence_port.sumOccurrenceCountBetween(start_of_day, end_of_day);

        return new StatistiquesGlobalesV1(
                business_platforms.stream()
                        .filter(p -> p.isActive() && !suspended_developers.contains(p.developer_id()))
                        .count(),
                individuals.stream().filter(user -> user.isActive() && !user.isSuspended()).count(),
                objets,
                mesures_aujourdhui,
                alertes_aujourdhui,
                suspendus,
                buildRegistrationTrend30j(business_platforms),
                buildMeasurementTrend30j(),
                buildPlanDistribution()
        );
    }

    private List<TendanceJournaliereV1> buildMeasurementTrend30j() {
        return buildDailyMeasurementTrend(TREND_DAYS, null);
    }

    private List<TendanceJournaliereV1> buildMeasurementTrend7j(UUID platformId) {
        return buildDailyMeasurementTrend(7, platformId);
    }

    private List<TendanceJournaliereV1> buildDailyMeasurementTrend(int days, UUID platformId) {
        List<TendanceJournaliereV1> trend = new ArrayList<>(days);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int offset = days - 1; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            Instant from = startOfUtcDay(day);
            Instant to = from.plusSeconds(86400);
            long volume;
            if (platformId == null) {
                volume = measurement_persistence_port.sumOccurrenceCountBetween(from, to);
            } else {
                volume = measurement_persistence_port.sumOccurrenceCountByPlatformIdBetween(platformId, from, to);
            }
            trend.add(new TendanceJournaliereV1(day.toString(), volume));
        }
        return trend;
    }

    private List<CroissanceInscriptionV1> buildRegistrationTrend30j(List<Platform> business_platforms) {
        List<CroissanceInscriptionV1> trend = new ArrayList<>(TREND_DAYS);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int offset = TREND_DAYS - 1; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            Instant from = startOfUtcDay(day);
            Instant to = from.plusSeconds(86400);
            long plateformes = business_platforms.stream()
                    .filter(p -> !p.created_at().isBefore(from) && p.created_at().isBefore(to))
                    .count();
            long particuliers = user_persistence_port.countByRoleCreatedBetween(UserRole.INDIVIDUAL, from, to);
            trend.add(new CroissanceInscriptionV1(day.toString(), plateformes, particuliers));
        }
        return trend;
    }

    private List<TendanceJournaliereV1> buildAlertTrend7j(UUID platform_id) {
        List<TendanceJournaliereV1> trend = new ArrayList<>(7);
        LocalDate today = LocalDate.now(ZoneOffset.UTC);
        for (int offset = 6; offset >= 0; offset--) {
            LocalDate day = today.minusDays(offset);
            Instant from = startOfUtcDay(day);
            Instant to = from.plusSeconds(86400);
            AlertFilter filter = new AlertFilter(
                    platform_id, null, null, null, null, null, null, null, null, from, to
            );
            long volume = manage_alerts_use_case.summary(filter).total();
            trend.add(new TendanceJournaliereV1(day.toString(), volume));
        }
        return trend;
    }

    private List<RepartitionPlanV1> buildPlanDistribution() {
        Map<String, Long> counts = subscription_persistence_port.findAllActive().stream()
                .collect(Collectors.groupingBy(Subscription::name, LinkedHashMap::new, Collectors.counting()));
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Long>comparingByKey(String.CASE_INSENSITIVE_ORDER))
                .map(entry -> new RepartitionPlanV1(entry.getKey(), entry.getValue()))
                .toList();
    }

    private static Instant startOfUtcDay(LocalDate day) {
        return day.atStartOfDay().toInstant(ZoneOffset.UTC);
    }
}
