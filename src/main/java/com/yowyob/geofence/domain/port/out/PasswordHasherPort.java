package com.yowyob.geofence.domain.port.out;

/**
 * Secondary port for password hash and verification.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
public interface PasswordHasherPort {

    String hash(String raw_password);

    boolean matches(String raw_password, String hashed_password);
}
