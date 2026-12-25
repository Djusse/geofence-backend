package com.yowyob.geofence.domain.port.out;

import com.yowyob.geofence.domain.model.KernelLocationObservation;
import com.yowyob.geofence.domain.model.KernelNetworkObservation;

import java.util.UUID;

/**
 * Outgoing port for forwarding telemetry observations to the Kernel's resource tracker.
 *
 * <p>Implementations call the Kernel endpoints:
 * <ul>
 *   <li>{@code POST /api/resources/{resourceId}/location-observations} for GPS data</li>
 *   <li>{@code POST /api/resources/{resourceId}/network-observations} for connectivity data</li>
 * </ul>
 * </p>
 *
 * <p>This integration allows all Yowyob applications that share the Kernel to read
 * live device positions and network status without querying Yeofencer directly.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public interface KernelTelemetryPort {

    /**
     * Pushes a geolocation observation to the Kernel resource tracker.
     *
     * @param observation the location data snapshot
     * @param userToken   Bearer token forwarded to the Kernel; may be {@code null}
     */
    void recordLocationObservation(KernelLocationObservation observation, String userToken);

    /**
     * Pushes a network connectivity observation to the Kernel resource tracker.
     *
     * @param observation the network status snapshot
     * @param userToken   Bearer token forwarded to the Kernel; may be {@code null}
     */
    void recordNetworkObservation(KernelNetworkObservation observation, String userToken);

    /**
     * Resolves the Kernel resource identifier linked to a given Yeofencer object or device.
     * Returns {@code null} if no mapping exists yet.
     *
     * @param geofenceObjectId the local Yeofencer object / device identifier
     * @return the Kernel-assigned resource UUID, or {@code null}
     */
    UUID resolveKernelResourceId(UUID geofenceObjectId);
}
