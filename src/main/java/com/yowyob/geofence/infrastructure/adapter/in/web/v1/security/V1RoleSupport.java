package com.yowyob.geofence.infrastructure.adapter.in.web.v1.security;

import com.yowyob.geofence.domain.model.UserRole;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

/**
 * Role checks for {@code /v1} protected areas.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public final class V1RoleSupport {

    private V1RoleSupport() {
    }

    public static void requireDeveloper(V1Authentication authentication) {
        if (authentication.role() != UserRole.DEVELOPER) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé aux administrateurs plateforme.");
        }
    }

    public static void requireSuperAdmin(V1Authentication authentication) {
        if (authentication.role() != UserRole.SUPER_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Accès réservé au super administrateur.");
        }
    }
}
