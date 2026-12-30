package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.InactivePlatformException;
import com.yowyob.geofence.domain.exception.PlatformNotFoundException;
import com.yowyob.geofence.domain.exception.PlatformObjectAlreadyExistsException;
import com.yowyob.geofence.domain.exception.PlatformObjectLimitExceededException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.exception.SubscriptionNotFoundException;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PlatformObjectSummary;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase;
import com.yowyob.geofence.domain.port.in.ManagePlatformObjectUseCase;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

/**
 * Application service for platform object management.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Service
public class PlatformObjectService implements ManagePlatformObjectUseCase {

    private final PlatformPersistencePort platform_persistence_port;
    private final PlatformObjectPersistencePort object_persistence_port;
    private final GetActiveSubscriptionUseCase get_active_subscription_use_case;
    private final ManageObjectImagesUseCase manage_object_images_use_case;
    private final PlanLimitsResolver plan_limits_resolver;

    /** Sans résolveur de plan : limites portées par l'abonnement (tests unitaires). */
    public PlatformObjectService(
            PlatformPersistencePort platform_persistence_port,
            PlatformObjectPersistencePort object_persistence_port,
            GetActiveSubscriptionUseCase get_active_subscription_use_case,
            ManageObjectImagesUseCase manage_object_images_use_case
    ) {
        this(platform_persistence_port, object_persistence_port, get_active_subscription_use_case,
                manage_object_images_use_case, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public PlatformObjectService(
            PlatformPersistencePort platform_persistence_port,
            PlatformObjectPersistencePort object_persistence_port,
            GetActiveSubscriptionUseCase get_active_subscription_use_case,
            ManageObjectImagesUseCase manage_object_images_use_case,
            PlanLimitsResolver plan_limits_resolver
    ) {
        this.platform_persistence_port = platform_persistence_port;
        this.object_persistence_port = object_persistence_port;
        this.get_active_subscription_use_case = get_active_subscription_use_case;
        this.manage_object_images_use_case = manage_object_images_use_case;
        this.plan_limits_resolver = plan_limits_resolver;
    }

    @Override
    public PlatformObject registerObject(
            UUID platform_id,
            String name,
            UUID external_identifier,
            String description,
            String object_type,
            String external_user_id
    ) {
        Platform platform = requireActivePlatform(platform_id);
        if (external_identifier == null) {
            throw new IllegalArgumentException("External identifier is required");
        }

        Optional<PlatformObject> existing = object_persistence_port
                .findByPlatformIdAndExternalIdentifier(platform_id, external_identifier);
        if (existing.isPresent()) {
            throw new PlatformObjectAlreadyExistsException(
                    "Object with external identifier already exists on platform: " + external_identifier
            );
        }

        // P5 : l'identifiant utilisateur externe doit rester unique au sein d'une plateforme.
        String normalized_external_user_id = normalizeExternalUserId(external_user_id);
        if (normalized_external_user_id != null
                && object_persistence_port
                        .findFirstByPlatformIdAndExternalUserId(platform_id, normalized_external_user_id)
                        .isPresent()) {
            throw new PlatformObjectAlreadyExistsException(
                    "Object with external user identifier already exists on platform: "
                            + normalized_external_user_id
            );
        }

        int max_objects = resolveMaxObjectsPerPlatform(platform);
        long current_count = object_persistence_port.countByPlatformId(platform_id);
        // -1 means unlimited
        if (max_objects > 0 && current_count >= max_objects) {
            throw new PlatformObjectLimitExceededException(
                    "Object limit reached for platform (Limit: " + max_objects + ")"
            );
        }

        PlatformObject object = PlatformObject.create(
                platform_id, name, external_identifier, description, object_type, normalized_external_user_id
        );
        return object_persistence_port.save(object);
    }

    /**
     * Trims the partner-side user identifier and turns blank input into {@code null} so the
     * uniqueness check and the stored value stay consistent.
     */
    private static String normalizeExternalUserId(String external_user_id) {
        if (external_user_id == null) {
            return null;
        }
        String trimmed = external_user_id.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    @Override
    public PlatformObject updateObject(
            UUID platform_id,
            UUID object_id,
            String name,
            String description,
            String object_type
    ) {
        PlatformObject object = requireObjectOnPlatform(platform_id, object_id);
        object.updateDetails(name, description, object_type);
        return object_persistence_port.save(object);
    }

    @Override
    public PlatformObject activateObject(UUID platform_id, UUID object_id) {
        PlatformObject object = requireObjectOnPlatform(platform_id, object_id);
        object.activate();
        return object_persistence_port.save(object);
    }

    @Override
    public PlatformObject deactivateObject(UUID platform_id, UUID object_id) {
        PlatformObject object = requireObjectOnPlatform(platform_id, object_id);
        object.deactivate();
        return object_persistence_port.save(object);
    }

    @Override
    public void deleteObject(UUID platform_id, UUID object_id) {
        requireObjectOnPlatform(platform_id, object_id);
        manage_object_images_use_case.deleteAllImages(object_id);
        object_persistence_port.deleteById(object_id);
    }

    @Override
    public Optional<PlatformObject> getObject(UUID platform_id, UUID object_id) {
        return object_persistence_port.findById(object_id)
                .filter(obj -> obj.platform_id().equals(platform_id));
    }

    @Override
    public Optional<PlatformObject> getObjectByExternalIdentifier(UUID platform_id, UUID external_identifier) {
        return object_persistence_port.findByPlatformIdAndExternalIdentifier(platform_id, external_identifier);
    }

    @Override
    public List<PlatformObject> listObjects(UUID platform_id) {
        requirePlatform(platform_id);
        return object_persistence_port.findAllByPlatformId(platform_id);
    }

    @Override
    public PlatformObjectSummary getObjectSummary(UUID platform_id) {
        Platform platform = requirePlatform(platform_id);
        int max_objects = resolveMaxObjectsPerPlatform(platform);
        long total = object_persistence_port.countByPlatformId(platform_id);
        long active = object_persistence_port.countByPlatformIdAndActive(platform_id, true);
        long inactive = object_persistence_port.countByPlatformIdAndActive(platform_id, false);
        long remaining = Math.max(0, max_objects - total);
        return new PlatformObjectSummary(total, active, inactive, max_objects, remaining);
    }

    private Platform requirePlatform(UUID platform_id) {
        return platform_persistence_port.findById(platform_id)
                .orElseThrow(() -> new PlatformNotFoundException("Platform not found: " + platform_id));
    }

    private Platform requireActivePlatform(UUID platform_id) {
        Platform platform = requirePlatform(platform_id);
        if (!platform.isActive()) {
            throw new InactivePlatformException("Platform is inactive: " + platform_id);
        }
        return platform;
    }

    private PlatformObject requireObjectOnPlatform(UUID platform_id, UUID object_id) {
        PlatformObject object = object_persistence_port.findById(object_id)
                .orElseThrow(() -> new PlatformObjectNotFoundException("Object not found: " + object_id));
        if (!object.platform_id().equals(platform_id)) {
            throw new PlatformObjectNotFoundException(
                    "Object " + object_id + " does not belong to platform " + platform_id
            );
        }
        return object;
    }

    private int resolveMaxObjectsPerPlatform(Platform platform) {
        Subscription active_sub = get_active_subscription_use_case
                .getActiveSubscription(platform.developer_id())
                .orElseThrow(() -> new SubscriptionNotFoundException(
                        "No active subscription found for developer: " + platform.developer_id()
                ));

        if (!active_sub.isActive()) {
            throw new SubscriptionNotFoundException("Active subscription is expired or inactive.");
        }

        if (plan_limits_resolver != null) {
            // Le plan du catalogue fait foi (modifiable par le superAdmin à tout moment).
            return plan_limits_resolver.maxObjects(active_sub);
        }
        int max_objects = 1;
        if (active_sub instanceof DeveloperSubscription developer_sub) {
            max_objects = developer_sub.maxObjectsPerPlatform();
        } else if (active_sub instanceof IndividualSubscription individual_sub) {
            max_objects = individual_sub.maxObjects();
        }
        return max_objects;
    }
}
