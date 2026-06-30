package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.UserAccount;

import java.util.UUID;

/**
 * Input port for updating the authenticated user's profile and preferences.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface UpdateUserProfileUseCase {

    UserAccount updateProfile(UUID user_id, String first_name, String last_name);

    UserAccount updatePreferences(
            UUID user_id,
            String locale,
            String timezone,
            Boolean email_notifications,
            Boolean daily_summary,
            String theme
    );

    void changePassword(UUID user_id, String current_password, String new_password);

    UserAccount changeEmail(UUID user_id, String current_password, String new_email);
}
