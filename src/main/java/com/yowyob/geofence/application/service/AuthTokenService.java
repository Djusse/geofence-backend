package com.yowyob.geofence.application.service;

import com.yowyob.geofence.application.i18n.Messages;
import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserActionToken;
import com.yowyob.geofence.domain.model.UserActionTokenType;
import com.yowyob.geofence.domain.port.in.ManageAuthTokensUseCase;
import com.yowyob.geofence.domain.port.out.EmailSenderPort;
import com.yowyob.geofence.domain.port.out.PasswordHasherPort;
import com.yowyob.geofence.domain.port.out.UserActionTokenPersistencePort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URLEncoder;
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

    private static final Logger LOG = LoggerFactory.getLogger(AuthTokenService.class);
    private static final int TOKEN_BYTES = 32;
    private static final long EMAIL_TOKEN_HOURS = 48;
    private static final long RESET_TOKEN_HOURS = 2;

    private final UserPersistencePort user_persistence_port;
    private final UserActionTokenPersistencePort user_action_token_persistence_port;
    private final PasswordHasherPort password_hasher_port;
    private final EmailSenderPort email_sender_port;
    /**
     * Public base URL of the frontend, used to build the action links embedded
     * in emails. Hard-coding {@code http://localhost:3000} made every link
     * unusable outside a developer machine.
     */
    private final String frontend_url;
    private final SecureRandom secure_random = new SecureRandom();

    public AuthTokenService(
            UserPersistencePort user_persistence_port,
            UserActionTokenPersistencePort user_action_token_persistence_port,
            PasswordHasherPort password_hasher_port,
            EmailSenderPort email_sender_port,
            @Value("${geofence.frontend-url:http://localhost:3000}") String frontend_url
    ) {
        this.user_persistence_port = user_persistence_port;
        this.user_action_token_persistence_port = user_action_token_persistence_port;
        this.password_hasher_port = password_hasher_port;
        this.email_sender_port = email_sender_port;
        this.frontend_url = frontend_url == null || frontend_url.isBlank()
                ? "http://localhost:3000"
                : frontend_url.replaceAll("/+$", "");
    }

    @Override
    public void issueEmailVerification(UUID user_id) {
        UserAccount user = requireUser(user_id);
        // Do not short-circuit on isEmailVerified() — the caller may have just
        // called markEmailUnverified() in the same transaction; re-reading from
        // persistence could return a stale cached instance.  We always (re-)issue
        // a verification token here.
        String raw_token = issueToken(user.id(), UserActionTokenType.EMAIL_VERIFICATION, EMAIL_TOKEN_HOURS);

        String encoded_token = URLEncoder.encode(raw_token, StandardCharsets.UTF_8);
        String url = frontend_url + "/verify-email?token=" + encoded_token;

        // Le jeton n'apparaît nulle part dans l'email : le bouton (et le lien
        // de repli texte) sont les seuls moyens de l'utiliser. Cela évite qu'un
        // code copié à la main soit transmis par erreur ou indexé.
        Messages.Lang lang = Messages.fromTag(user.getLocale());
        String textFallback = Messages.pick(lang,
                "Bienvenue sur Yowfencer !\n\nMerci de vous être inscrit. Pour valider votre adresse e-mail et "
                        + "activer votre compte, ouvrez ce lien :\n\n" + url + "\n\nCe lien expire dans 48 heures. "
                        + "Si vous n'êtes pas à l'origine de cette inscription, ignorez cet e-mail.",
                "Welcome to Yowfencer!\n\nThank you for signing up. To confirm your email address and activate "
                        + "your account, open this link:\n\n" + url + "\n\nThis link expires in 48 hours. "
                        + "If you did not sign up, please ignore this email.");

        String htmlBody = EmailTemplateHelper.buildHtmlEmail(
                lang,
                Messages.pick(lang, "Activez votre compte Yowfencer", "Activate your Yowfencer account"),
                Messages.pick(lang, "Bienvenue sur Yowfencer !", "Welcome to Yowfencer!"),
                Messages.pick(lang,
                        "Merci de vous être inscrit. Cliquez sur le bouton ci-dessous pour valider votre adresse e-mail et activer votre compte.",
                        "Thank you for signing up. Click the button below to confirm your email address and activate your account."),
                "",
                Messages.pick(lang, "Activer mon compte", "Activate my account"),
                url
        );

        email_sender_port.sendHtml(
                user.email(),
                Messages.pick(lang, "Vérification de votre compte Yowfencer", "Verify your Yowfencer account"),
                htmlBody,
                textFallback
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
            LOG.warn("Password reset requested with null/blank email");
            return;
        }
        String normalizedEmail = normalizeEmail(email);
        LOG.info("Password reset requested for email: {}", normalizedEmail);
        user_persistence_port.findByEmail(normalizedEmail).ifPresent(user -> {
            LOG.info("User found for password reset: userId={} email={}", user.id(), user.email());
            String raw_token = issueToken(user.id(), UserActionTokenType.PASSWORD_RESET, RESET_TOKEN_HOURS);

            String encoded_token = URLEncoder.encode(raw_token, StandardCharsets.UTF_8);
            String url = frontend_url + "/reset-password?token=" + encoded_token;

            // Même principe : aucun code affiché, uniquement le bouton.
            Messages.Lang lang = Messages.fromTag(user.getLocale());
            String textFallback = Messages.pick(lang,
                    "Bonjour,\n\nVous avez demandé la réinitialisation de votre mot de passe Yowfencer. Pour choisir "
                            + "un nouveau mot de passe, ouvrez ce lien :\n\n" + url + "\n\nCe lien expire dans 2 heures. "
                            + "Si vous n'êtes pas à l'origine de cette demande, ignorez cet e-mail : votre mot de passe reste inchangé.",
                    "Hello,\n\nYou asked to reset your Yowfencer password. To choose a new password, open this link:\n\n"
                            + url + "\n\nThis link expires in 2 hours. If you did not ask for this, ignore this email: "
                            + "your password stays unchanged.");

            String htmlBody = EmailTemplateHelper.buildHtmlEmail(
                    lang,
                    Messages.pick(lang, "Réinitialisation de votre mot de passe", "Reset your password"),
                    Messages.pick(lang, "Demande de réinitialisation", "Password reset request"),
                    Messages.pick(lang,
                            "Cliquez sur le bouton ci-dessous pour choisir un nouveau mot de passe. Si vous n'êtes pas à l'origine de cette demande, ignorez cet e-mail.",
                            "Click the button below to choose a new password. If you did not ask for this, ignore this email."),
                    "",
                    Messages.pick(lang, "Réinitialiser le mot de passe", "Reset password"),
                    url
            );

            email_sender_port.sendHtml(
                    user.email(),
                    Messages.pick(lang, "Réinitialisation de mot de passe Yowfencer", "Yowfencer password reset"),
                    htmlBody,
                    textFallback
            );
            LOG.info("Password reset email sent to: {}", user.email());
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
        String token_hash = hashToken(raw_token.trim());
        LOG.debug("Looking for token: type={} hash={}", token_type, token_hash);
        UserActionToken token = user_action_token_persistence_port
                .findByHashAndType(token_hash, token_type)
                .orElseThrow(() -> {
                    LOG.warn("Token not found in DB: type={} hash={}", token_type, token_hash);
                    return new IllegalArgumentException("Token invalide ou expiré.");
                });
        LOG.debug("Token found: id={} expires_at={} used_at={} isExpired={} isUsed={}", 
                token.id(), token.expiresAt(), token.usedAt(), token.isExpired(), token.isUsed());
        if (token.isUsed() || token.isExpired()) {
            LOG.warn("Token validation failed: isUsed={} isExpired={} expires_at={} now={}", 
                    token.isUsed(), token.isExpired(), token.expiresAt(), Instant.now());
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
