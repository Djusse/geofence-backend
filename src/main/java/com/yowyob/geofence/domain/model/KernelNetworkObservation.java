package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.UUID;

/**
 * Represents a network observation to be pushed to the Kernel resource tracker.
 * Maps to the Kernel {@code POST /api/resources/{resourceId}/network-observations} body.
 *
 * @param resourceId  the Kernel resource identifier linked to the Yowfencer object/device
 * @param signalType  type of network signal (e.g., "WIFI", "4G", "LORAWAN", "ZIGBEE")
 * @param signalStrengthDbm  signal strength in dBm (optional)
 * @param isConnected whether the device is online
 * @param ipAddress   IP address of the device (optional)
 * @param macAddress  MAC address (optional)
 * @param observedAt  timestamp of the observation; defaults to now if null
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public record KernelNetworkObservation(
        UUID resourceId,
        String signalType,
        Integer signalStrengthDbm,
        boolean isConnected,
        String ipAddress,
        String macAddress,
        Instant observedAt
) {}
