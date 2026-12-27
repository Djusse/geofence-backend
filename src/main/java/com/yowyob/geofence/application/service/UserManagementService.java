package com.yowyob.geofence.application.service;

import com.yowyob.geofence.config.SuperAdminProperties;
import com.yowyob.geofence.domain.exception.InactiveAccountException;
import com.yowyob.geofence.domain.exception.SuspendedAccountException;
import com.yowyob.geofence.domain.exception.InvalidCredentialsException;
import com.yowyob.geofence.domain.exception.SuperAdminLimitExceededException;
import com.yowyob.geofence.domain.exception.UserAlreadyExistsException;
import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.DeleteUserUseCase;
import com.yowyob.geofence.domain.port.in.LoginUseCase;
import com.yowyob.geofence.domain.port.in.RegisterUserUseCase;
import com.yowyob.geofence.domain.port.in.ResetPasswordUseCase;
import com.yowyob.geofence.domain.port.in.UpdateUserProfileUseCase;
import com.yowyob.geofence.domain.port.out.PasswordHasherPort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import com.yowyob.geofence.domain.port.in.SubscribeUserUseCase;
import java.math.BigDecimal;
import java.time.Instant;
import java.util.Locale;
import java.util.UUID;

/**
 * Application service implementing user management use cases.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@Service
public class UserManagementService implements
        RegisterUserUseCase, LoginUseCase, ResetPasswordUseCase, DeleteUserUseCase, UpdateUserProfileUseCase {

    private final UserPersistencePort user_persistence_port;
    private final PasswordHasherPort password_hasher_port;
    private final SuperAdminProperties super_admin_properties;
    private final SubscribeUserUseCase subscribe_user_use_case;
    private final com.yowyob.geofence.domain.port.out.KernelClientPort kernel_client_port;
    private final V1PlansCatalog v1_plans_catalog;

    /** Sans catalogue de plans : limites historiques en dur (tests unitaires). */
    public UserManagementService(
            UserPersistencePort user_persistence_port,
            PasswordHasherPort password_hasher_port,
            SuperAdminProperties super_admin_properties,
            SubscribeUserUseCase subscribe_user_use_case,
            com.yowyob.geofence.domain.port.out.KernelClientPort kernel_client_port
    ) {
        this(user_persistence_port, password_hasher_port, super_admin_properties,
                subscribe_user_use_case, kernel_client_port, null);
    }

    @org.springframework.beans.factory.annotation.Autowired
    public UserManagementService(
            UserPersistencePort user_persistence_port,
            PasswordHasherPort password_hasher_port,
            SuperAdminProperties super_admin_properties,
            SubscribeUserUseCase subscribe_user_use_case,
            com.yowyob.geofence.domain.port.out.KernelClientPort kernel_client_port,
            V1PlansCatalog v1_plans_catalog
    ) {
        this.user_persistence_port = user_persistence_port;
        this.password_hasher_port = password_hasher_port;
        this.super_admin_properties = super_admin_properties;
        this.subscribe_user_use_case = subscribe_user_use_case;
        this.kernel_client_port = kernel_client_port;
        this.v1_plans_catalog = v1_plans_catalog;
    }

    @Override
    public UserAccount register(
            String first_name,
            String last_name,
            String email,
            String username,
            String raw_password,
            UserRole role
    ) {
        validateRequired("first_name", first_name);
        validateRequired("last_name", last_name);
        validateRequired("email", email);
        validateRequired("username", username);
        validateRequired("raw_password", raw_password);

        String normalized_email = normalizeEmail(email);
        String normalized_username = username.trim().toLowerCase(Locale.ROOT);
        ensureUniqueIdentifiers(normalized_email, normalized_username);
        enforceSuperAdminLimit(role);

        String password_hash = password_hasher_port.hash(raw_password);
        UserAccount user_account = UserAccount.createAccount(
                first_name.trim(),
                last_name.trim(),
                normalized_email,
                normalized_username,
                password_hash,
                role
        );
        UserAccount savedUser = user_persistence_port.save(user_account);

        try {
            java.util.List<String> emptyStringList = java.util.List.of();
            java.util.List<java.util.UUID> emptyUuidList = java.util.List.of();
            com.yowyob.geofence.domain.model.KernelActorOnboarding onboarding = new com.yowyob.geofence.domain.model.KernelActorOnboarding(
                    null,
                    first_name.trim(),
                    last_name.trim(),
                    first_name.trim() + " " + last_name.trim(),
                    null,
                    normalized_email,
                    null,
                    "USER",
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    role != UserRole.DEVELOPER,
                    true,
                    false,
                    true,
                    role.name(),
                    emptyStringList,
                    emptyStringList,
                    emptyUuidList,
                    emptyUuidList,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null,
                    null
            );

            reactor.core.scheduler.Schedulers.boundedElastic().schedule(() -> {
                try {
                    kernel_client_port.createActor(onboarding, null);
                } catch (Exception e) {
                    org.slf4j.LoggerFactory.getLogger(UserManagementService.class)
                            .error("Failed to register actor in Kernel for user email: " + normalized_email, e);
                }
            });
        } catch (Exception e) {
            // Catch configuration or initialization issues
        }

        // Assign default subscription if not SUPER_ADMIN.
        // Les limites viennent du plan gratuit du catalogue : c'est ce que l'API annonce
        // (GET /v1/abonnement) et ce que les contrôles de quota doivent appliquer.
        if (role == UserRole.INDIVIDUAL) {
            DefaultPlan plan = defaultPlan(false, "Default Individual", 5, 3);
            subscribe_user_use_case.subscribeIndividual(
                    savedUser.id(), plan.name(), plan.price(), plan.currency(),
                    Instant.now().plus(java.time.Duration.ofDays(30)),
                    plan.max_objects(), plan.max_parameters()
            );
        } else if (role == UserRole.DEVELOPER) {
            DefaultPlan plan = defaultPlan(true, "Default Developer", 5, 3);
            subscribe_user_use_case.subscribeDeveloper(
                    savedUser.id(), plan.name(), plan.price(), plan.currency(),
                    Instant.now().plus(java.time.Duration.ofDays(30)),
                    plan.max_objects(), plan.max_parameters()
            );
        }

        return savedUser;
    }

    @Override
    public UserAccount login(String email, String raw_password) {
        validateRequired("email", email);
        validateRequired("raw_password", raw_password);

        String normalized_email = normalizeEmail(email);
        UserAccount user_account = user_persistence_port.findByEmail(normalized_email)
                .orElseThrow(() -> new InvalidCredentialsException("Email ou mot de passe incorrect."));

        if (!user_account.isActive()) {
            throw new InactiveAccountException("Ce compte est désactivé.");
        }

        if (user_account.isSuspended()) {
            throw new SuspendedAccountException("Ce compte est suspendu. Contactez l'administrateur.");
        }

        if (!user_account.isEmailVerified()) {
            throw new InactiveAccountException("Email non vérifié.");
        }

        boolean password_matches = password_hasher_port.matches(raw_password, user_account.passwordHash());
        if (!password_matches) {
            throw new InvalidCredentialsException("Email ou mot de passe incorrect.");
        }

        user_account.login();
        return user_persistence_port.save(user_account);
    }

    @Override
    public void resetPassword(String username, String new_raw_password) {
        validateRequired("username", username);
        validateRequired("new_raw_password", new_raw_password);

        String normalized_username = username.trim().toLowerCase(Locale.ROOT);
        UserAccount user_account = user_persistence_port.findByUsername(normalized_username)
                .orElseThrow(() -> new UserNotFoundException("User not found for username: " + normalized_username));

        if (!user_account.isActive()) {
            throw new InactiveAccountException("Cannot reset password for inactive account.");
        }
        rejectSuperAdmin(user_account);

        user_account.resetPassword(password_hasher_port.hash(new_raw_password));
        user_persistence_port.save(user_account);
    }

    @Override
    public void deleteAccount(UUID user_id) {
        UserAccount user_account = user_persistence_port.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found for id: " + user_id));
        rejectSuperAdmin(user_account);
        user_account.deleteAccount();
        user_persistence_port.save(user_account);
    }

    @Override
    public UserAccount updateProfile(UUID user_id, String first_name, String last_name) {
        validateRequired("first_name", first_name);
        validateRequired("last_name", last_name);
        UserAccount user_account = user_persistence_port.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found for id: " + user_id));
        user_account.updateProfile(first_name.trim(), last_name.trim());
        return user_persistence_port.save(user_account);
    }

    @Override
    public UserAccount updatePreferences(
            UUID user_id,
            String locale,
            String timezone,
            Boolean email_notifications,
            Boolean daily_summary,
            String theme
    ) {
        UserAccount user_account = user_persistence_port.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found for id: " + user_id));
        if (locale != null) {
            user_account.setLocale(locale);
        }
        if (timezone != null) {
            user_account.setTimezone(timezone);
        }
        if (email_notifications != null) {
            user_account.setEmailNotifications(email_notifications);
        }
        if (daily_summary != null) {
            user_account.setDailySummary(daily_summary);
        }
        if (theme != null) {
            user_account.setTheme(theme);
        }
        return user_persistence_port.save(user_account);
    }

    @Override
    public void changePassword(UUID user_id, String current_password, String new_password) {
        validateRequired("current_password", current_password);
        validateRequired("new_password", new_password);
        UserAccount user_account = user_persistence_port.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found for id: " + user_id));
        if (!password_hasher_port.matches(current_password, user_account.passwordHash())) {
            throw new InvalidCredentialsException("Mot de passe actuel incorrect.");
        }
        user_account.resetPassword(password_hasher_port.hash(new_password));
        user_persistence_port.save(user_account);
    }

    @Override
    public UserAccount changeEmail(UUID user_id, String current_password, String new_email) {
        validateRequired("current_password", current_password);
        validateRequired("new_email", new_email);
        String normalized_email = normalizeEmail(new_email);
        UserAccount user_account = user_persistence_port.findById(user_id)
                .orElseThrow(() -> new UserNotFoundException("User not found for id: " + user_id));
        if (!password_hasher_port.matches(current_password, user_account.passwordHash())) {
            throw new InvalidCredentialsException("Mot de passe actuel incorrect.");
        }
        if (user_persistence_port.existsByEmail(normalized_email)
                && !normalized_email.equals(user_account.email())) {
            throw new UserAlreadyExistsException("Email already used: " + normalized_email);
        }
        user_account.updateEmail(normalized_email);
        return user_persistence_port.save(user_account);
    }

    private void ensureUniqueIdentifiers(String normalized_email, String normalized_username) {
        // Check email — if already taken, give a precise message indicating the account type
        user_persistence_port.findByEmail(normalized_email).ifPresent(existing -> {
            String type_label = switch (existing.role()) {
                case DEVELOPER -> "Plateforme";
                case SUPER_ADMIN -> "SuperAdmin";
                default -> "Particulier";
            };
            throw new UserAlreadyExistsException(
                "Cet email est déjà utilisé par un compte " + type_label +
                ". Veuillez utiliser une autre adresse email ou vous connecter."
            );
        });
        if (user_persistence_port.existsByUsername(normalized_username)) {
            throw new UserAlreadyExistsException("Username already used: " + normalized_username);
        }
    }

    /**
     * Ces opérations sont exposées sans authentification par l'ancienne API /api/users : elles ne
     * doivent jamais toucher le compte superAdmin, qui passe par son profil ou l'email de réinitialisation.
     */
    private static void rejectSuperAdmin(UserAccount user_account) {
        if (user_account.role() == UserRole.SUPER_ADMIN) {
            throw new IllegalArgumentException("Opération interdite sur le compte superAdmin.");
        }
    }

    private void enforceSuperAdminLimit(UserRole role) {
        if (role != UserRole.SUPER_ADMIN) {
            return;
        }
        long active_super_admin_count = user_persistence_port.countActiveByRole(UserRole.SUPER_ADMIN);
        if (active_super_admin_count >= super_admin_properties.getMaxActive()) {
            throw new SuperAdminLimitExceededException(
                    "Super admin limit reached. Current max active: " + super_admin_properties.getMaxActive()
            );
        }
    }

    private static void validateRequired(String field_name, String value) {
        if (!StringUtils.hasText(value)) {
            throw new IllegalArgumentException(field_name + " is required.");
        }
    }

    private static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    private record DefaultPlan(String name, BigDecimal price, String currency, int max_objects, int max_parameters) {}

    private DefaultPlan defaultPlan(boolean platform, String fallback_name, int fallback_objects, int fallback_parameters) {
        if (v1_plans_catalog != null) {
            try {
                var plan = platform ? v1_plans_catalog.defaultForPlateforme() : v1_plans_catalog.defaultForParticulier();
                int objects = plan.limites().maxObjets();
                int parameters = plan.limites().maxParametresParObjet();
                return new DefaultPlan(
                        plan.nom(),
                        plan.prix() != null ? plan.prix() : BigDecimal.ZERO,
                        plan.devise(),
                        objects == 0 ? fallback_objects : objects,
                        parameters == 0 ? fallback_parameters : parameters
                );
            } catch (RuntimeException e) {
                org.slf4j.LoggerFactory.getLogger(UserManagementService.class)
                        .warn("Plan par défaut indisponible, limites historiques appliquées: {}", e.getMessage());
            }
        }
        return new DefaultPlan(fallback_name, BigDecimal.ZERO, null, fallback_objects, fallback_parameters);
    }
}
