package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.InactivePlatformException;
import com.yowyob.geofence.domain.exception.PlatformNotFoundException;
import com.yowyob.geofence.domain.exception.PlatformObjectAlreadyExistsException;
import com.yowyob.geofence.domain.exception.PlatformObjectLimitExceededException;
import com.yowyob.geofence.domain.exception.PlatformObjectNotFoundException;
import com.yowyob.geofence.domain.exception.SubscriptionNotFoundException;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.Platform;
import com.yowyob.geofence.domain.model.PlatformObject;
import com.yowyob.geofence.domain.model.PlatformObjectSummary;
import com.yowyob.geofence.domain.model.Subscription;
import com.yowyob.geofence.domain.port.in.GetActiveSubscriptionUseCase;
import com.yowyob.geofence.domain.port.in.ManageObjectImagesUseCase;
import com.yowyob.geofence.domain.port.out.PlatformObjectPersistencePort;
import com.yowyob.geofence.domain.port.out.PlatformPersistencePort;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Exhaustive unit tests for {@link PlatformObjectService}.
 */
class PlatformObjectServiceTest {

    private PlatformPersistencePort platform_persistence;
    private PlatformObjectPersistencePort object_persistence;
    private GetActiveSubscriptionUseCase active_sub_use_case;
    private ManageObjectImagesUseCase object_images_use_case;
    private PlatformObjectService service;

    private UUID platform_id;
    private UUID developer_id;
    private Platform active_platform;
    private DeveloperSubscription developer_sub;

    @BeforeEach
    void setUp() {
        platform_persistence = mock(PlatformPersistencePort.class);
        object_persistence = mock(PlatformObjectPersistencePort.class);
        active_sub_use_case = mock(GetActiveSubscriptionUseCase.class);
        object_images_use_case = mock(ManageObjectImagesUseCase.class);
        service = new PlatformObjectService(
                platform_persistence, object_persistence, active_sub_use_case, object_images_use_case
        );

        platform_id = UUID.randomUUID();
        developer_id = UUID.randomUUID();
        active_platform = new Platform(
                platform_id, developer_id, "Platform", "desc", true,
                Instant.now(), Instant.now(), null
        );
        developer_sub = new DeveloperSubscription(
                UUID.randomUUID(), developer_id, "Dev Plan", BigDecimal.TEN,
                true, Instant.now().plus(Duration.ofDays(30)), Instant.now(), Instant.now(), 2, 3
        );
    }

    @Test
    void shouldRegisterObjectSuccessfully() {
        UUID external_id = UUID.randomUUID();
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(active_platform));
        when(object_persistence.findByPlatformIdAndExternalIdentifier(platform_id, external_id))
                .thenReturn(Optional.empty());
        when(active_sub_use_case.getActiveSubscription(developer_id)).thenReturn(Optional.of(developer_sub));
        when(object_persistence.countByPlatformId(platform_id)).thenReturn(0L);
        when(object_persistence.save(any(PlatformObject.class))).thenAnswer(inv -> inv.getArgument(0));

        PlatformObject result = service.registerObject(platform_id, "Truck 1", external_id);

        assertThat(result.name()).isEqualTo("Truck 1");
        assertThat(result.external_identifier()).isEqualTo(external_id);
        assertThat(result.platform_id()).isEqualTo(platform_id);
        assertThat(result.isActive()).isTrue();
    }

    @Test
    void shouldThrowWhenPlatformNotFoundOnRegister() {
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registerObject(platform_id, "Obj", UUID.randomUUID()))
                .isInstanceOf(PlatformNotFoundException.class);
    }

    @Test
    void shouldThrowWhenPlatformInactiveOnRegister() {
        Platform inactive = new Platform(
                platform_id, developer_id, "P", "d", false,
                Instant.now(), Instant.now(), null
        );
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(inactive));

        assertThatThrownBy(() -> service.registerObject(platform_id, "Obj", UUID.randomUUID()))
                .isInstanceOf(InactivePlatformException.class)
                .hasMessageContaining("Platform is inactive");
    }

    @Test
    void shouldThrowWhenExternalIdentifierAlreadyExists() {
        UUID external_id = UUID.randomUUID();
        PlatformObject existing = PlatformObject.create(platform_id, "Existing", external_id);
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(active_platform));
        when(object_persistence.findByPlatformIdAndExternalIdentifier(platform_id, external_id))
                .thenReturn(Optional.of(existing));

        assertThatThrownBy(() -> service.registerObject(platform_id, "New", external_id))
                .isInstanceOf(PlatformObjectAlreadyExistsException.class);
    }

    @Test
    void shouldThrowWhenObjectLimitExceeded() {
        UUID external_id = UUID.randomUUID();
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(active_platform));
        when(object_persistence.findByPlatformIdAndExternalIdentifier(platform_id, external_id))
                .thenReturn(Optional.empty());
        when(active_sub_use_case.getActiveSubscription(developer_id)).thenReturn(Optional.of(developer_sub));
        when(object_persistence.countByPlatformId(platform_id)).thenReturn(3L);

        assertThatThrownBy(() -> service.registerObject(platform_id, "Obj", external_id))
                .isInstanceOf(PlatformObjectLimitExceededException.class)
                .hasMessageContaining("Object limit reached");
    }

    @Test
    void shouldThrowWhenSubscriptionNotFoundOnRegister() {
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(active_platform));
        when(object_persistence.findByPlatformIdAndExternalIdentifier(eq(platform_id), any()))
                .thenReturn(Optional.empty());
        when(active_sub_use_case.getActiveSubscription(developer_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.registerObject(platform_id, "Obj", UUID.randomUUID()))
                .isInstanceOf(SubscriptionNotFoundException.class);
    }

    @Test
    void shouldThrowWhenSubscriptionExpiredOnRegister() {
        DeveloperSubscription expired = new DeveloperSubscription(
                UUID.randomUUID(), developer_id, "Expired", BigDecimal.ZERO,
                false, Instant.now().minus(Duration.ofDays(1)), Instant.now(), Instant.now(), 2, 3
        );
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(active_platform));
        when(object_persistence.findByPlatformIdAndExternalIdentifier(eq(platform_id), any()))
                .thenReturn(Optional.empty());
        when(active_sub_use_case.getActiveSubscription(developer_id)).thenReturn(Optional.of(expired));

        assertThatThrownBy(() -> service.registerObject(platform_id, "Obj", UUID.randomUUID()))
                .isInstanceOf(SubscriptionNotFoundException.class)
                .hasMessageContaining("expired or inactive");
    }

    @Test
    void shouldThrowWhenExternalIdentifierIsNull() {
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(active_platform));

        assertThatThrownBy(() -> service.registerObject(platform_id, "Obj", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("External identifier is required");
    }

    @Test
    void shouldUpdateObjectName() {
        UUID object_id = UUID.randomUUID();
        PlatformObject object = new PlatformObject(
                object_id, platform_id, "Old", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));
        when(object_persistence.save(any(PlatformObject.class))).thenAnswer(inv -> inv.getArgument(0));

        PlatformObject updated = service.updateObject(platform_id, object_id, "New");

        assertThat(updated.name()).isEqualTo("New");
    }

    @Test
    void shouldThrowWhenUpdatingUnknownObject() {
        UUID object_id = UUID.randomUUID();
        when(object_persistence.findById(object_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.updateObject(platform_id, object_id, "Name"))
                .isInstanceOf(PlatformObjectNotFoundException.class);
    }

    @Test
    void shouldThrowWhenObjectBelongsToAnotherPlatformOnUpdate() {
        UUID object_id = UUID.randomUUID();
        PlatformObject object = PlatformObject.create(UUID.randomUUID(), "Obj", UUID.randomUUID());
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));

        assertThatThrownBy(() -> service.updateObject(platform_id, object_id, "Name"))
                .isInstanceOf(PlatformObjectNotFoundException.class)
                .hasMessageContaining("does not belong to platform");
    }

    @Test
    void shouldActivateAndDeactivateObject() {
        UUID object_id = UUID.randomUUID();
        PlatformObject object = new PlatformObject(
                object_id, platform_id, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));
        when(object_persistence.save(any(PlatformObject.class))).thenAnswer(inv -> inv.getArgument(0));

        PlatformObject deactivated = service.deactivateObject(platform_id, object_id);
        assertThat(deactivated.isActive()).isFalse();

        PlatformObject activated = service.activateObject(platform_id, object_id);
        assertThat(activated.isActive()).isTrue();
    }

    @Test
    void shouldDeleteObject() {
        UUID object_id = UUID.randomUUID();
        PlatformObject object = new PlatformObject(
                object_id, platform_id, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));

        service.deleteObject(platform_id, object_id);

        verify(object_images_use_case).deleteAllImages(object_id);
        verify(object_persistence).deleteById(object_id);
    }

    @Test
    void shouldGetObjectByIdWhenOnPlatform() {
        UUID object_id = UUID.randomUUID();
        PlatformObject object = new PlatformObject(
                object_id, platform_id, "Obj", UUID.randomUUID(), true, Instant.now(), Instant.now()
        );
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));

        Optional<PlatformObject> result = service.getObject(platform_id, object_id);

        assertThat(result).isPresent();
    }

    @Test
    void shouldReturnEmptyWhenObjectOnWrongPlatform() {
        UUID object_id = UUID.randomUUID();
        PlatformObject object = PlatformObject.create(UUID.randomUUID(), "Obj", UUID.randomUUID());
        when(object_persistence.findById(object_id)).thenReturn(Optional.of(object));

        Optional<PlatformObject> result = service.getObject(platform_id, object_id);

        assertThat(result).isEmpty();
    }

    @Test
    void shouldGetObjectByExternalIdentifier() {
        UUID external_id = UUID.randomUUID();
        PlatformObject object = PlatformObject.create(platform_id, "Obj", external_id);
        when(object_persistence.findByPlatformIdAndExternalIdentifier(platform_id, external_id))
                .thenReturn(Optional.of(object));

        Optional<PlatformObject> result = service.getObjectByExternalIdentifier(platform_id, external_id);

        assertThat(result).contains(object);
    }

    @Test
    void shouldListObjectsForPlatform() {
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(active_platform));
        PlatformObject object = PlatformObject.create(platform_id, "Obj", UUID.randomUUID());
        when(object_persistence.findAllByPlatformId(platform_id)).thenReturn(List.of(object));

        List<PlatformObject> result = service.listObjects(platform_id);

        assertThat(result).hasSize(1);
    }

    @Test
    void shouldGetObjectSummary() {
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.of(active_platform));
        when(active_sub_use_case.getActiveSubscription(developer_id)).thenReturn(Optional.of(developer_sub));
        when(object_persistence.countByPlatformId(platform_id)).thenReturn(2L);
        when(object_persistence.countByPlatformIdAndActive(platform_id, true)).thenReturn(1L);
        when(object_persistence.countByPlatformIdAndActive(platform_id, false)).thenReturn(1L);

        PlatformObjectSummary summary = service.getObjectSummary(platform_id);

        assertThat(summary.total_objects()).isEqualTo(2);
        assertThat(summary.active_objects()).isEqualTo(1);
        assertThat(summary.inactive_objects()).isEqualTo(1);
        // developer_sub : 2 objets max par plateforme, 2 déjà créés.
        assertThat(summary.max_objects_allowed()).isEqualTo(2);
        assertThat(summary.remaining_slots()).isEqualTo(0);
    }

    @Test
    void shouldThrowWhenListingObjectsOnUnknownPlatform() {
        when(platform_persistence.findById(platform_id)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.listObjects(platform_id))
                .isInstanceOf(PlatformNotFoundException.class);
    }
}
