package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.model.NotificationChannel;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.ResolvedRecipient;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.model.Webhook;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Resolves the notification recipient for an alert.
 *
 * <p>In the current model every object belongs to a platform owned by a developer, so
 * alerts route to that developer: via the platform webhook when one is active, otherwise
 * by email. The {@code INDIVIDUAL} branch is kept for when direct object ownership by an
 * individual is introduced.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-04
 */
@Service
public class RecipientResolver {

    private final PlatformObjectPersistencePort objects;
    private final PlatformPersistencePort platforms;
    private final UserPersistencePort users;

    public RecipientResolver(
            PlatformObjectPersistencePort objects,
            PlatformPersistencePort platforms,
            UserPersistencePort users
    ) {
        this.objects = objects;
        this.platforms = platforms;
        this.users = users;
    }

    public ResolvedRecipient resolve(PlatformObject object) {
        Platform platform = platforms.findById(object.platform_id()).orElse(null);
        if (platform == null) {
            return ResolvedRecipient.none(object.platform_id());
        }
        Optional<UserAccount> developer = users.findById(platform.developer_id());
        Webhook webhook = platform.webhook();
        boolean webhookActive = webhook != null && webhook.isActive();

        if (webhookActive) {
            return new ResolvedRecipient(
                    platform.id(), platform.developer_id(), developer.map(UserAccount::role).orElse(UserRole.DEVELOPER),
                    NotificationChannel.WEBHOOK, webhook,
                    developer.map(UserAccount::email).orElse(null)
            );
        }
        return developer
                .map(dev -> new ResolvedRecipient(
                        platform.id(), platform.developer_id(), dev.role(),
                        NotificationChannel.EMAIL, null, dev.email()
                ))
                .orElseGet(() -> ResolvedRecipient.none(platform.id()));
    }
}
