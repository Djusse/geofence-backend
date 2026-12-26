package com.yowyob.geofence.application.service;

import com.yowyob.geofence.config.SuperAdminProperties;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.out.PasswordHasherPort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.UUID;

/**
 * Garantit qu'un superAdmin peut se connecter par email et mot de passe.
 *
 * <p>Les identifiants de configuration ne sont appliqués qu'à un compte neuf ou marqué par la
 * migration V27. Un mot de passe déjà choisi n'est donc jamais écrasé par un redémarrage.
 *
 * @author Yowyob Geofence Team
 * @since 2026-12-26
 */
@Component
public class SuperAdminInitializer implements ApplicationRunner {

    /** Marqueur posé par la migration V27. */
    static final String INITIAL_MARKER = "{INITIAL}";

    private static final Logger LOG = LoggerFactory.getLogger(SuperAdminInitializer.class);

    private final UserPersistencePort users;
    private final PasswordHasherPort password_hasher;
    private final SuperAdminProperties properties;

    public SuperAdminInitializer(
            UserPersistencePort users,
            PasswordHasherPort password_hasher,
            SuperAdminProperties properties
    ) {
        this.users = users;
        this.password_hasher = password_hasher;
        this.properties = properties;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        String email = properties.getEmail().trim().toLowerCase(Locale.ROOT);
        List<UserAccount> admins = users.findAllByRole(UserRole.SUPER_ADMIN).stream()
                .filter(UserAccount::isActive)
                .toList();

        if (admins.isEmpty()) {
            if (users.existsByEmail(email)) {
                LOG.error("Aucun superAdmin actif et l'email {} est déjà pris : compte non créé.", email);
                return;
            }
            String username = users.existsByUsername("superadmin")
                    ? "superadmin-" + UUID.randomUUID().toString().substring(0, 8)
                    : "superadmin";
            users.save(UserAccount.createAccount("Super", "Admin", email, username,
                    password_hasher.hash(properties.getPassword()), UserRole.SUPER_ADMIN));
            LOG.warn("Compte superAdmin {} créé avec le mot de passe par défaut : changez-le.", email);
            return;
        }

        admins.stream().filter(admin -> INITIAL_MARKER.equals(admin.passwordHash())).forEach(admin -> {
            if (!email.equals(admin.email())) {
                if (users.existsByEmail(email)) {
                    LOG.error("Email {} déjà pris : le superAdmin garde {}.", email, admin.email());
                } else {
                    admin.updateEmail(email);
                }
            }
            admin.resetPassword(password_hasher.hash(properties.getPassword()));
            users.save(admin);
            LOG.warn("SuperAdmin {} initialisé avec le mot de passe par défaut : changez-le.", admin.email());
        });

        if (admins.size() > 1) {
            LOG.warn("{} comptes superAdmin actifs, un seul est attendu.", admins.size());
        }
    }

    /** Vrai tant que le compte utilise encore le mot de passe d'installation. */
    public boolean usesDefaultPassword(UUID user_id) {
        return users.findById(user_id)
                .map(user -> password_hasher.matches(properties.getPassword(), user.passwordHash()))
                .orElse(false);
    }
}
