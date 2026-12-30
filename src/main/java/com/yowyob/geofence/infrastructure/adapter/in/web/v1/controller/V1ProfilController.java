package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import org.springframework.web.server.ResponseStatusException;
import org.springframework.http.HttpStatus;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;
import com.yowyob.geofence.application.service.ProfilePhotoService;
import com.yowyob.geofence.application.service.V1JwtRevocationService;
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
import org.springframework.core.io.buffer.DataBufferLimitException;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.codec.multipart.FilePart;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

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
    private final V1JwtRevocationService v1_jwt_revocation_service;
    private final JwtTokenProvider jwt_token_provider;
    private final ProfilePhotoService profile_photo_service;

    public V1ProfilController(
            UpdateUserProfileUseCase update_user_profile_use_case,
            DeleteUserUseCase delete_user_use_case,
            LoginUseCase login_use_case,
            UserPersistencePort user_persistence_port,
            V1PlatformContextService v1_platform_context_service,
            V1JwtRevocationService v1_jwt_revocation_service,
            JwtTokenProvider jwt_token_provider,
            ProfilePhotoService profile_photo_service
    ) {
        this.update_user_profile_use_case = update_user_profile_use_case;
        this.delete_user_use_case = delete_user_use_case;
        this.login_use_case = login_use_case;
        this.user_persistence_port = user_persistence_port;
        this.v1_platform_context_service = v1_platform_context_service;
        this.v1_jwt_revocation_service = v1_jwt_revocation_service;
        this.jwt_token_provider = jwt_token_provider;
        this.profile_photo_service = profile_photo_service;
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

    @PostMapping(path = "/photo", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public Mono<ResponseEntity<UtilisateurV1>> uploadPhoto(
            ServerWebExchange exchange,
            @RequestPart("file") FilePart file
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return DataBufferUtils.join(file.content(), ProfilePhotoService.MAX_BYTES)
                .onErrorMap(DataBufferLimitException.class, e -> ProfilePhotoService.tooLarge())
                .map(buffer -> {
                    byte[] bytes = new byte[buffer.readableByteCount()];
                    buffer.read(bytes);
                    DataBufferUtils.release(buffer);
                    return bytes;
                })
                .defaultIfEmpty(new byte[0])
                .publishOn(Schedulers.boundedElastic())
                .map(bytes -> ResponseEntity.ok(
                        toUtilisateur(profile_photo_service.replace(authentication.user_id(), bytes), authentication)));
    }

    @DeleteMapping("/photo")
    public Mono<ResponseEntity<UtilisateurV1>> deletePhoto(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        return Mono.just(ResponseEntity.ok(
                toUtilisateur(profile_photo_service.remove(authentication.user_id()), authentication)));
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
        if (nouveau.length() < 8) {
            throw new IllegalArgumentException("Le mot de passe doit contenir au moins 8 caractères.");
        }
        update_user_profile_use_case.changePassword(
                authentication.user_id(),
                body.get("motDePasseActuel"),
                nouveau
        );
        // Un mot de passe changé ferme les autres sessions, éventuellement compromises.
        closeOtherSessions(authentication);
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
                describeDevice(exchange.getRequest().getHeaders().getFirst("User-Agent")),
                clientIp(exchange),
                null,
                user.lastLoginAt() != null ? user.lastLoginAt() : user.updatedAt(),
                true
        );
        return Mono.just(ResponseEntity.ok(List.of(session)));
    }

    @PostMapping("/sessions/deconnecter-autres")
    public Mono<ResponseEntity<Void>> disconnectOtherSessions(ServerWebExchange exchange) {
        closeOtherSessions(V1AuthenticationWebFilter.requireAuthentication(exchange));
        return Mono.just(ResponseEntity.noContent().build());
    }

    private void closeOtherSessions(V1Authentication authentication) {
        if (authentication.raw_jwt_token() == null) {
            return; // appel par clé API : aucune session à conserver ni à fermer
        }
        v1_jwt_revocation_service.revokeOthers(
                authentication.user_id(),
                jwt_token_provider.extractTokenId(jwt_token_provider.parseClaims(authentication.raw_jwt_token()))
        );
    }

    private static String clientIp(ServerWebExchange exchange) {
        String forwarded = exchange.getRequest().getHeaders().getFirst("X-Real-IP");
        if (forwarded != null && !forwarded.isBlank()) {
            return forwarded.trim();
        }
        var remote = exchange.getRequest().getRemoteAddress();
        return remote != null && remote.getAddress() != null ? remote.getAddress().getHostAddress() : "—";
    }

    /** « Chrome — Linux » à partir de l'en-tête User-Agent. */
    private static String describeDevice(String user_agent) {
        String ua = user_agent == null ? "" : user_agent;
        String browser = ua.contains("Edg/") ? "Edge" : ua.contains("Firefox/") ? "Firefox"
                : ua.contains("Chrome/") ? "Chrome" : ua.contains("Safari/") ? "Safari" : "Session courante";
        String system = ua.contains("Android") ? "Android" : ua.contains("iPhone") || ua.contains("iPad") ? "iOS"
                : ua.contains("Windows") ? "Windows" : ua.contains("Mac OS") ? "macOS" : ua.contains("Linux") ? "Linux" : null;
        return system == null ? browser : browser + " — " + system;
    }

    @DeleteMapping
    public Mono<ResponseEntity<Void>> deleteAccount(
            ServerWebExchange exchange,
            @RequestBody Map<String, String> body
    ) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        UserAccount user = user_persistence_port.findById(authentication.user_id()).orElseThrow();
        if (user.role() == UserRole.SUPER_ADMIN) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Le compte superAdmin ne peut pas être supprimé.");
        }
        try {
            login_use_case.login(user.email(), body.get("motDePasse"));
        } catch (InvalidCredentialsException exception) {
            throw new IllegalArgumentException("Mot de passe incorrect.");
        }
        profile_photo_service.remove(authentication.user_id());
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
