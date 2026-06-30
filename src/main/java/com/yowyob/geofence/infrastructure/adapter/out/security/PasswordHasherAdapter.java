package com.yowyob.geofence.infrastructure.adapter.out.security;

import com.yowyob.geofence.domain.port.out.PasswordHasherPort;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * BCrypt-based implementation of password hashing port.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Component
public class PasswordHasherAdapter implements PasswordHasherPort {

    private final PasswordEncoder password_encoder = new BCryptPasswordEncoder();

    @Override
    public String hash(String raw_password) {
        return password_encoder.encode(raw_password);
    }

    @Override
    public boolean matches(String raw_password, String hashed_password) {
        return password_encoder.matches(raw_password, hashed_password);
    }
}
