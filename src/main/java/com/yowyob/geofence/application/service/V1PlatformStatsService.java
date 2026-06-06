package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.AlertFilter;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.ManageAlertsUseCase;
import com.yowyob.geofence.domain.port.out.DevicePersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesGlobalesV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.StatistiquesOrganisationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.TendanceJournaliereV1;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Computes organisation and global statistics for {@code /v1} dashboards.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
public class V1PlatformStatsService {

    private final PlatformPersistencePort platform_persistence_port;
    private final PlatformObjectPersistencePort object_persistence_port;
    private final DevicePersistencePort device_persistence_port;
    private final UserPersistencePort user_persistence_port;
    private final ManageAlertsUseCase manage_alerts_use_case;
    private final GetActiveSubscriptionUseCase get_active_subscription_use_case;

    public V1PlatformStatsService(
            PlatformPersistencePort platform_persistence_port,
            PlatformObjectPersistencePort object_persistence_port,
            DevicePersistencePort device_persistence_port,
            UserPersistencePort user_persistence_port,
            ManageAlertsUseCase manage_alerts_use_case,
            GetActiveSubscriptionUseCase get_active_subscription_use_case
    ) {
        this.platform_persistence_port = platform_persistence_port;
        this.object_persistence_port = object_persistence_port;
        this.device_persistence_port = device_persistence_port;
        this.user_persistence_port = user_persistence_port;
        this.manage_alerts_use_case = manage_alerts_use_case;
        this.get_active_subscription_use_case = get_active_subscription_use_case;
    }

    public StatistiquesOrganisationV1 computeOrganisationStats(UUID platform_id) {
        List<PlatformObject> objects = object_persistence_port.findAllByPlatformId(platform_id);
        long appareils_actifs = 0;
        long appareils_inactifs = 0;
        for (PlatformObject object : objects) {
            appareils_actifs += device_persistence_port.countByObjectIdAndActive(object.id(), true);
            appareils_inactifs += device_persistence_port.countByObjectIdAndActive(object.id(), false);
        }
        Instant start_of_day = LocalDate.now(ZoneOffset.UTC).atStartOfDay().toInstant(ZoneOffset.UTC);
        AlertFilter filter = new AlertFilter(
                platform_id, null, null, null, null, null, null, null, null, start_of_day, null
        );
        long alertes_aujourdhui = manage_alerts_use_case.summary(filter).total();
        return new StatistiquesOrganisationV1(
                1,
                objects.size(),
                0,
                alertes_aujourdhui,
                appareils_actifs,
                appareils_inactifs,
                buildTrend7j(),
                buildTrend7j()
        );
    }

    public StatistiquesGlobalesV1 computeGlobalStats() {
        List<Platform> platforms = platform_persistence_port.findAll();
        List<UserAccount> developers = user_persistence_port.findAllByRole(UserRole.DEVELOPER);
        List<UserAccount> individuals = user_persistence_port.findAllByRole(UserRole.INDIVIDUAL);
        long objets = platforms.stream()
                .mapToLong(platform -> object_persistence_port.countByPlatformId(platform.id()))
                .sum();
        long suspendus = developers.stream().filter(UserAccount::isSuspended).count()
                + individuals.stream().filter(UserAccount::isSuspended).count();
        return new StatistiquesGlobalesV1(
                platforms.stream().filter(Platform::isActive).count(),
                individuals.stream().filter(user -> user.isActive() && !user.isSuspended()).count(),
                objets,
                0,
                0,
                suspendus,
                List.of(),
                List.of(),
                List.of()
        );
    }

    private List<TendanceJournaliereV1> buildTrend7j() {
        List<TendanceJournaliereV1> trend = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            String date = LocalDate.now(ZoneOffset.UTC).minusDays(i).toString();
            trend.add(new TendanceJournaliereV1(date, 0));
        }
        return trend;
    }
}
