package com.yowyob.geofence.infrastructure.persistence.tenant;

import lombok.extern.slf4j.Slf4j;

@Slf4j
public class TenantContext {

    private static final ThreadLocal<String> CURRENT_TENANT = new ThreadLocal<>();
    public static final String DEFAULT_TENANT = "core"; // Le schéma par défaut (global)

    public static void setTenantId(String tenantId) {
        log.debug("Setting current tenant schema to: {}", tenantId);
        CURRENT_TENANT.set(tenantId);
    }

    public static String getTenantId() {
        String tenant = CURRENT_TENANT.get();
        return tenant != null ? tenant : DEFAULT_TENANT;
    }

    public static void clear() {
        log.debug("Clearing tenant schema context");
        CURRENT_TENANT.remove();
    }
}
