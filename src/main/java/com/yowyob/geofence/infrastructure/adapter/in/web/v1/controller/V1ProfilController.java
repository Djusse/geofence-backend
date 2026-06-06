package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.exception.InvalidCredentialsException;
import com.yowyob.geofence.domain.port.in.DeleteUserUseCase;
import com.yowyob.geofence.domain.port.in.LoginUseCase;
import com.yowyob.geofence.domain.port.in.UpdateUserProfileUseCase;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.EntreeHistoriqueConnexionV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.PreferencesUtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.UtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Profile endpoints for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/profil")
public class V1ProfilController {

    private final UpdateUserProfileUseCase update_user_profile_use_case;
    private final DeleteUserUseCase delete_user_use_case;
    private final LoginUseCase login_use_case;
    private final UserPersistencePort user_persistence_port;
    private final V1PlatformContextService v1_platform_context_service;

    public V1ProfilController(
            UpdateUserProfileUseCase update_user_profile_use_case,
            DeleteUserUseCase delete_user_use_case,
            LoginUseCase login_use_case,
            UserPersistencePort user_persistence_port,
            V1PlatformContextService v1_platform_context_service
    ) {
        this.update_user_profile_use_case = update_user_profile_use_case;
        this.delete_user_use_case = delete_user_use_case;
        this.login_use_case = login_use_case;
        this.user_persistence_port = user_persistence_port;
        this.v1_platform_context_service = v1_platform_context_service;
    }

    @PatchMapping
    public Mono<ResponseEntity<UtilisateurV1>> updateProfile(
            ServerWebExchange exchange,
            @RequestBody Map<String, String> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        UserAccount user = update_user_profile_use_case.updateProfile(
                authentication.user_id(),
                body.get("prenom"),
                body.get("nom")
        );
        return Mono.just(ResponseEntity.ok(toUtilisateur(user, authentication)));
    }

    @PatchMapping("/preferences")
    public Mono<ResponseEntity<PreferencesUtilisateurV1>> updatePreferences(
            ServerWebExchange exchange,
            @RequestBody Map<String, Object> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        UserAccount user = update_user_profile_use_case.updatePreferences(
                authentication.user_id(),
                (String) body.get("langue"),
                (String) body.get("fuseauHoraire"),
                (Boolean) body.get("notificationsEmail"),
                (Boolean) body.get("resumeJournalier"),
                (String) body.get("theme")
        );
        return Mono.just(ResponseEntity.ok(V1Mapper.toPreferences(user)));
    }

    @PostMapping("/changer-mot-de-passe")
    public Mono<ResponseEntity<Void>> changePassword(
            ServerWebExchange exchange,
            @RequestBody Map<String, String> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        String nouveau = body.get("nouveauMotDePasse");
        String confirmation = body.get("confirmationMotDePasse");
        if (nouveau == null || !nouveau.equals(confirmation)) {
            throw new IllegalArgumentException("Les mots de passe ne correspondent pas.");
        }
        update_user_profile_use_case.changePassword(
                authentication.user_id(),
                body.get("motDePasseActuel"),
                nouveau
        );
        return Mono.just(ResponseEntity.noContent().build());
    }

    @PostMapping("/changer-email")
    public Mono<ResponseEntity<Void>> changeEmail(
            ServerWebExchange exchange,
            @RequestBody Map<String, String> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        update_user_profile_use_case.changeEmail(
                authentication.user_id(),
                body.get("motDePasse"),
                body.get("nouvelEmail")
        );
        return Mono.just(ResponseEntity.noContent().build());
    }

    @GetMapping("/sessions")
    public Mono<ResponseEntity<List<EntreeHistoriqueConnexionV1>>> listSessions(
            ServerWebExchange exchange
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        UserAccount user = user_persistence_port.findById(authentication.user_id()).orElseThrow();
        EntreeHistoriqueConnexionV1 session = new EntreeHistoriqueConnexionV1(
                UUID.randomUUID(),
                user.id(),
                "Session courante",
                "127.0.0.1",
                null,
                user.lastLoginAt() != null ? user.lastLoginAt() : user.updatedAt(),
                true
        );
        return Mono.just(ResponseEntity.ok(List.of(session)));
    }

    @PostMapping("/sessions/deconnecter-autres")
    public Mono<ResponseEntity<Void>> disconnectOtherSessions(ServerWebExchange exchange) {
        V1AuthenticationWebFilter.requireAuthentication(exchange);
        return Mono.just(ResponseEntity.noContent().build());
    }

    @DeleteMapping
    public Mono<ResponseEntity<Void>> deleteAccount(
            ServerWebExchange exchange,
            @RequestBody Map<String, String> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        UserAccount user = user_persistence_port.findById(authentication.user_id()).orElseThrow();
        try {
            login_use_case.login(user.email(), body.get("motDePasse"));
        } catch (InvalidCredentialsException exception) {
            throw new IllegalArgumentException("Mot de passe incorrect.");
        }
        delete_user_use_case.deleteAccount(authentication.user_id());
        return Mono.just(ResponseEntity.noContent().build());
    }

    private UtilisateurV1 toUtilisateur(UserAccount user, V1Authentication authentication) {
        UUID platform_id = v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );
        return V1Mapper.toUtilisateur(user, platform_id);
    }
}
