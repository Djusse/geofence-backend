package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.KernelActor;
import com.yowyob.geofence.domain.model.KernelActorOnboarding;

import java.util.Optional;

/**
 * Outgoing port for communicating with the external Kernel API.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public interface KernelClientPort {

    /**
     * Retrieves the current authenticated actor details from the Kernel.
     *
     * @param userJwtToken the user Bearer token to relay
     * @return the actor details if found
     */
    Optional<KernelActor> getActorMe(String userJwtToken);

    /**
     * Updates/modifies the actor details.
     *
     * @param onboardingRequest the onboarding/update details
     * @param userJwtToken the user Bearer token to relay
     * @return the updated actor details
     */
    KernelActor updateActorMe(KernelActorOnboarding onboardingRequest, String userJwtToken);

    /**
     * Performs onboarding of a new actor.
     *
     * @param onboardingRequest the onboarding details
     * @param userJwtToken the user Bearer token to relay
     * @return the onboarded actor details
     */
    KernelActor onboardActor(KernelActorOnboarding onboardingRequest, String userJwtToken);

    /**
     * Registers a new actor in the system.
     *
     * @param onboardingRequest the actor registration details
     * @param userJwtToken the user Bearer token to relay
     * @return the registered actor details
     */
    KernelActor createActor(KernelActorOnboarding onboardingRequest, String userJwtToken);

    /**
     * Reactivates the current actor account.
     *
     * @param userJwtToken the user Bearer token to relay
     * @return the reactivated actor details
     */
    KernelActor reactivateActorMe(String userJwtToken);
}
