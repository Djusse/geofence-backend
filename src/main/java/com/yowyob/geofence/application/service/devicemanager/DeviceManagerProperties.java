package com.yowyob.geofence.application.service.devicemanager;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Settings of the sensor manager ({@code geofence.device-manager}). */
@Component
public class DeviceManagerProperties {

    private final boolean polling_enabled;
    private final boolean allow_private_networks;
    private final String secret_key;

    public DeviceManagerProperties(
            @Value("${geofence.device-manager.polling-enabled:true}") boolean polling_enabled,
            @Value("${geofence.device-manager.allow-private-networks:false}") boolean allow_private_networks,
            @Value("${geofence.device-manager.secret-key:${geofence.jwt.secret}}") String secret_key
    ) {
        this.polling_enabled = polling_enabled;
        this.allow_private_networks = allow_private_networks;
        this.secret_key = secret_key;
    }

    public boolean pollingEnabled() {
        return polling_enabled;
    }

    public boolean allowPrivateNetworks() {
        return allow_private_networks;
    }

    public String secretKey() {
        return secret_key;
    }
}
