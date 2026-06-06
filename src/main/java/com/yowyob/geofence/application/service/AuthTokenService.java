package com.yowyob.geofence.application.service;

import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserActionToken;
import com.yowyob.geofence.domain.model.UserActionTokenType;
import com.yowyob.geofence.domain.port.in.ManageAuthTokensUseCase;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.domain.port.out.PasswordHasherPort;
import com.yowyob.geofence.domain.port.out.UserActionTokenPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.Locale;
import java.util.UUID;

/**
 * Issues and validates email verification and password reset tokens.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@Service
@Transactional
public class AuthTokenService implements ManageAuthTokensUseCase {

    private static final int TOKEN_BYTES = 32;
    private static final long EMAIL_TOKEN_HOURS = 48;
    private static final long RESET_TOKEN_HOURS = 2;

    private final UserPersistencePort user_persistence_port;
    private final UserActionTokenPersistencePort user_action_token_persistence_port;
    private final PasswordHasherPort password_hasher_port;
    private final EmailSenderPort email_sender_port;
    private final SecureRandom secure_random = new SecureRandom();

    public AuthTokenService(
            UserPersistencePort user_persistence_port,
            UserActionTokenPersistencePort user_action_token_persistence_port,
            PasswordHasherPort password_hasher_port,
            EmailSenderPort email_sender_port
    ) {
        this.user_persistence_port = user_persistence_port;
        this.user_action_token_persistence_port = user_action_token_persistence_port;
        this.password_hasher_port = password_hasher_port;
        this.email_sender_port = email_sender_port;
    }

    @Override
    public void issueEmailVerification(UUID user_id) {
        UserAccount user = requireUser(user_id);
        if (user.isEmailVerified()) {
            return;
        }
        String raw_token = issueToken(user.id(), UserActionTokenType.EMAIL_VERIFICATION, EMAIL_TOKEN_HOURS);
        email_sender_port.send(
                user.email(),
                "Vérification de votre compte Geofence",
                "Utilisez ce token pour vérifier votre email : " + raw_token
        );
    }

    @Override
    public void verifyEmail(String token) {
        UserActionToken action_token = requireValidToken(token, UserActionTokenType.EMAIL_VERIFICATION);
        UserAccount user = requireUser(action_token.userId());
        user.markEmailVerified();
        user_persistence_port.save(user);
        action_token.markUsed();
        user_action_token_persistence_port.save(action_token);
    }

    @Override
    public void resendEmailVerification(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        user_persistence_port.findByEmail(normalizeEmail(email)).ifPresent(user -> {
            if (!user.isEmailVerified()) {
                issueEmailVerification(user.id());
            }
        });
    }

    @Override
    public void requestPasswordReset(String email) {
        if (email == null || email.isBlank()) {
            return;
        }
        user_persistence_port.findByEmail(normalizeEmail(email)).ifPresent(user -> {
            String raw_token = issueToken(user.id(), UserActionTokenType.PASSWORD_RESET, RESET_TOKEN_HOURS);
            email_sender_port.send(
                    user.email(),
                    "Réinitialisation de mot de passe Geofence",
                    "Utilisez ce token pour réinitialiser votre mot de passe : " + raw_token
            );
        });
    }

    @Override
    public void resetPasswordWithToken(String token, String new_raw_password) {
        UserActionToken action_token = requireValidToken(token, UserActionTokenType.PASSWORD_RESET);
        UserAccount user = requireUser(action_token.userId());
        user.resetPassword(password_hasher_port.hash(new_raw_password));
        user_persistence_port.save(user);
        action_token.markUsed();
        user_action_token_persistence_port.save(action_token);
    }

    @Override
    public UserAccount markEmailUnverified(UUID user_id) {
        UserAccount user = requireUser(user_id);
        user.markEmailUnverified();
        return user_persistence_port.save(user);
    }

    private String issueToken(UUID user_id, UserActionTokenType token_type, long validity_hours) {
        user_action_token_persistence_port.deleteByUserIdAndType(user_id, token_type);
        String raw_token = generateRawToken();
        UserActionToken token = UserActionToken.create(
                user_id,
                hashToken(raw_token),
                token_type,
                Instant.now().plus(validity_hours, ChronoUnit.HOURS)
        );
        user_action_token_persistence_port.save(token);
        return raw_token;
    }

    private UserActionToken requireValidToken(String raw_token, UserActionTokenType token_type) {
        if (raw_token == null || raw_token.isBlank()) {
            throw new IllegalArgumentException("Token requis.");
        }
        UserActionToken token = user_action_token_persistence_port
                .findByHashAndType(hashToken(raw_token.trim()), token_type)
                .orElseThrow(() -> new IllegalArgumentException("Token invalide ou expiré."));
        if (token.isUsed() || token.isExpired()) {
            throw new IllegalArgumentException("Token invalide ou expiré.");
        }
        return token;
    }

    private UserAccount requireUser(UUID user_id) {
        return user_persistence_port.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found: " + user_id));
    }

    private String generateRawToken() {
        byte[] bytes = new byte[TOKEN_BYTES];
        secure_random.nextBytes(bytes);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static String hashToken(String raw_token) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            byte[] hash = digest.digest(raw_token.getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder(hash.length * 2);
            for (byte value : hash) {
                hex.append(String.format("%02x", value));
            }
            return hex.toString();
        } catch (Exception exception) {
            throw new IllegalStateException("Unable to hash token.", exception);
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }
}
