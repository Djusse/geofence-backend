package com.yowyob.geofence.domain.port.in;

import com.yowyob.geofence.domain.model.UserAccount;

import java.util.UUID;

/**
 * Email verification and password reset token flows for the {@code /v1} auth API.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
public interface ManageAuthTokensUseCase {

    void issueEmailVerification(UUID user_id);

    void verifyEmail(String token);

    void resendEmailVerification(String email);

    void requestPasswordReset(String email);

    void resetPasswordWithToken(String token, String new_raw_password);

    UserAccount markEmailUnverified(UUID user_id);
}
