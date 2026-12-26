package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.RequestLanguage;
import com.yowyob.geofence.application.service.V1SystemSettingsService;
import com.yowyob.geofence.application.service.V1JwtRevocationService;
import com.yowyob.geofence.application.service.V1PlatformContextService;
import com.yowyob.geofence.domain.model.KernelActor;
import com.yowyob.geofence.domain.model.UserAccount;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.domain.port.in.CreatePlatformUseCase;
import com.yowyob.geofence.domain.port.in.EnsurePersonalPlatformUseCase;
import com.yowyob.geofence.domain.port.in.LoginUseCase;
import com.yowyob.geofence.domain.port.in.ManageAuthTokensUseCase;
import com.yowyob.geofence.domain.port.in.RegisterUserUseCase;
import com.yowyob.geofence.domain.port.out.KernelClientPort;
import com.yowyob.geofence.domain.port.out.UserPersistencePort;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponseAuthentificationV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ReponseInscriptionV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RequeteConnexionV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.RequeteInscriptionV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.UtilisateurV1;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.mapper.V1Mapper;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1Authentication;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.security.V1AuthenticationWebFilter;
import com.yowyob.geofence.infrastructure.adapter.out.security.JwtTokenProvider;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Authentication endpoints for the {@code /v1} frontend façade.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-06
 */
@RestController
@RequestMapping("/v1/auth")
public class V1AuthController {

    private final LoginUseCase login_use_case;
    private final RegisterUserUseCase register_user_use_case;
    private final ManageAuthTokensUseCase manage_auth_tokens_use_case;
    private final V1JwtRevocationService v1_jwt_revocation_service;
    private final CreatePlatformUseCase create_platform_use_case;
    private final EnsurePersonalPlatformUseCase ensure_personal_platform_use_case;
    private final V1PlatformContextService v1_platform_context_service;
    private final UserPersistencePort user_persistence_port;
    private final JwtTokenProvider jwt_token_provider;
    private final V1SystemSettingsService v1_system_settings_service;
    private final KernelClientPort kernel_client_port;

    public V1AuthController(
            LoginUseCase login_use_case,
            RegisterUserUseCase register_user_use_case,
            ManageAuthTokensUseCase manage_auth_tokens_use_case,
            V1JwtRevocationService v1_jwt_revocation_service,
            CreatePlatformUseCase create_platform_use_case,
            EnsurePersonalPlatformUseCase ensure_personal_platform_use_case,
            V1PlatformContextService v1_platform_context_service,
            UserPersistencePort user_persistence_port,
            JwtTokenProvider jwt_token_provider,
            V1SystemSettingsService v1_system_settings_service,
            KernelClientPort kernel_client_port
    ) {
        this.login_use_case = login_use_case;
        this.register_user_use_case = register_user_use_case;
        this.manage_auth_tokens_use_case = manage_auth_tokens_use_case;
        this.v1_jwt_revocation_service = v1_jwt_revocation_service;
        this.create_platform_use_case = create_platform_use_case;
        this.ensure_personal_platform_use_case = ensure_personal_platform_use_case;
        this.v1_platform_context_service = v1_platform_context_service;
        this.user_persistence_port = user_persistence_port;
        this.jwt_token_provider = jwt_token_provider;
        this.v1_system_settings_service = v1_system_settings_service;
        this.kernel_client_port = kernel_client_port;
    }

    @PostMapping("/login")
    public Mono<ResponseEntity<ReponseAuthentificationV1>> login(
            @Valid @RequestBody RequeteConnexionV1 request,
            ServerWebExchange exchange
    ) {
        UserAccount user = login_use_case.login(request.email(), request.motDePasse());
        if (user.role() != UserRole.SUPER_ADMIN) {
            v1_system_settings_service.requireNotInMaintenance(V1AuthenticationWebFilter.prefersEnglish(exchange));
        }
        return Mono.just(ResponseEntity.ok(buildAuthResponse(user)));
    }

    @PostMapping("/register")
    public Mono<ResponseEntity<ReponseInscriptionV1>> register(
            @Valid @RequestBody RequeteInscriptionV1 request,
            ServerWebExchange exchange
    ) {
        v1_system_settings_service.requireNotInMaintenance(V1AuthenticationWebFilter.prefersEnglish(exchange));
        if (!Boolean.TRUE.equals(request.acceptationCGU())) {
            throw new IllegalArgumentException("Les CGU doivent être acceptées.");
        }
        if (!request.motDePasse().equals(request.confirmationMotDePasse())) {
            throw new IllegalArgumentException("Les mots de passe ne correspondent pas.");
        }

        String effectivePrenom = request.isPlateforme() ? request.prenomAdmin() : request.prenom();
        String effectiveNom = request.isPlateforme() ? request.nomAdmin() : request.nom();

        if (effectivePrenom == null || effectivePrenom.isBlank()) {
            throw new IllegalArgumentException("Le prénom est requis.");
        }
        if (effectiveNom == null || effectiveNom.isBlank()) {
            throw new IllegalArgumentException("Le nom est requis.");
        }

        UserRole role = V1Mapper.roleFromInscription(request.isPlateforme());
        String username = V1Mapper.deriveUsernameFromEmail(request.email());
        UserAccount user = register_user_use_case.register(
                effectivePrenom,
                effectiveNom,
                request.email(),
                username,
                request.motDePasse(),
                role
        );
        // La langue du navigateur devient celle du compte, pour les e-mails qui suivent.
        if (V1AuthenticationWebFilter.prefersEnglish(exchange)) {
            user.setLocale("en");
            user_persistence_port.save(user);
        }

        if (role == UserRole.INDIVIDUAL) {
            ensure_personal_platform_use_case.ensurePersonalPlatform(user.id());
        } else if (request.isPlateforme()) {
            String platform_name = request.nomPlateforme().trim();
            create_platform_use_case.createPlatform(user.id(), platform_name, request.secteurActivite());
        }

        manage_auth_tokens_use_case.markEmailUnverified(user.id());
        manage_auth_tokens_use_case.issueEmailVerification(user.id());

        ReponseInscriptionV1 response = new ReponseInscriptionV1(
                RequestLanguage.translate(exchange, "Un email de vérification a été envoyé."),
                false
        );
        return Mono.just(ResponseEntity.status(HttpStatus.CREATED).body(response));
    }

    @PostMapping("/verify-email")
    public Mono<ResponseEntity<Map<String, Object>>> verifyEmail(@RequestBody Map<String, String> body,
            ServerWebExchange exchange) {
        manage_auth_tokens_use_case.verifyEmail(body.get("token"));
        return Mono.just(ResponseEntity.ok(Map.of(
                "message", RequestLanguage.translate(exchange, "Email vérifié avec succès."),
                "emailVerifie", true
        )));
    }

    @PostMapping("/resend-verification")
    public Mono<ResponseEntity<Map<String, String>>> resendVerification(@RequestBody Map<String, String> body,
            ServerWebExchange exchange) {
        manage_auth_tokens_use_case.resendEmailVerification(body.get("email"));
        return Mono.just(ResponseEntity.ok(Map.of("message", RequestLanguage.translate(exchange, "Si le compte existe, un email a été envoyé."))));
    }

    @PostMapping("/mot-de-passe-oublie")
    public Mono<ResponseEntity<Map<String, String>>> forgotPassword(@RequestBody Map<String, String> body,
            ServerWebExchange exchange) {
        manage_auth_tokens_use_case.requestPasswordReset(body.get("email"));
        return Mono.just(ResponseEntity.ok(Map.of("message", RequestLanguage.translate(exchange, "Si le compte existe, un email a été envoyé."))));
    }

    @PostMapping("/reinitialiser-mot-de-passe")
    public Mono<ResponseEntity<Void>> resetPassword(@RequestBody Map<String, String> body) {
        String token = body.get("token");
        String nouveau = body.get("nouveauMotDePasse");
        String confirmation = body.get("confirmationMotDePasse");
        if (token == null || token.isBlank()) {
            throw new IllegalArgumentException("Token requis.");
        }
        if (nouveau == null || !nouveau.equals(confirmation)) {
            throw new IllegalArgumentException("Les mots de passe ne correspondent pas.");
        }
        manage_auth_tokens_use_case.resetPasswordWithToken(token.trim(), nouveau);
        return Mono.just(ResponseEntity.noContent().build());
    }

    @PostMapping("/logout")
    public Mono<ResponseEntity<Void>> logout(ServerWebExchange exchange) {
        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization != null && authorization.startsWith("Bearer ")) {
            try {
                var claims = jwt_token_provider.parseClaims(authorization.substring(7).trim());
                v1_jwt_revocation_service.revoke(
                        jwt_token_provider.extractTokenId(claims),
                        jwt_token_provider.extractExpiration(claims)
                );
            } catch (Exception ignored) {
                // logout remains idempotent
            }
        }
        return Mono.just(ResponseEntity.noContent().build());
    }

    @PostMapping("/refresh")
    public Mono<ResponseEntity<ReponseAuthentificationV1>> refresh(ServerWebExchange exchange) {
        String authorization = exchange.getRequest().getHeaders().getFirst(HttpHeaders.AUTHORIZATION);
        if (authorization == null || !authorization.startsWith("Bearer ")) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "JWT requis.");
        }

        // Une signature invalide ou un jeton malformé doit produire un 401, pas
        // un 500 : `parseClaimsAllowExpired` lève une JwtException, désormais
        // convertie explicitement. Sans cela, un jeton corrompu côté client
        // remontait en erreur serveur et polluait les alertes système.
        final io.jsonwebtoken.Claims claims;
        try {
            claims = jwt_token_provider.parseClaimsAllowExpired(authorization.substring(7).trim());
        } catch (io.jsonwebtoken.JwtException | IllegalArgumentException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Jeton invalide ou expiré : reconnectez-vous.", exception);
        }

        final UUID user_id;
        try {
            user_id = jwt_token_provider.extractUserId(claims);
        } catch (RuntimeException exception) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED,
                    "Jeton invalide : sujet absent.", exception);
        }
        if (v1_jwt_revocation_service.isRevoked(
                user_id, jwt_token_provider.extractTokenId(claims), claims.getIssuedAt().toInstant())) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Session fermée : reconnectez-vous.");
        }
        UserRole role = jwt_token_provider.extractDomainRole(claims);
        UUID platform_id = jwt_token_provider.extractPlatformId(claims);
        UserAccount user = user_persistence_port.findById(user_id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Utilisateur introuvable."));
        if (!user.isActive() || user.isSuspended()) {
            throw new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Compte suspendu ou inactif.");
        }
        UUID resolved_platform_id = v1_platform_context_service.resolvePlatformId(user_id, role, platform_id);
        return Mono.just(ResponseEntity.ok(buildAuthResponse(user, resolved_platform_id)));
    }

    @GetMapping("/me")
    public Mono<ResponseEntity<UtilisateurV1>> me(ServerWebExchange exchange) {
        V1Authentication authentication = V1AuthenticationWebFilter.requireAuthentication(exchange);
        UserAccount user = user_persistence_port.findById(authentication.user_id())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Utilisateur introuvable."));
        UUID platform_id = v1_platform_context_service.resolvePlatformId(
                authentication.user_id(), authentication.role(), authentication.platform_id()
        );

        // Best-effort enrichment from Kernel — executed on boundedElastic to avoid blocking Netty I/O thread
        Mono<Optional<KernelActor>> kernel_actor_mono;
        if (authentication.raw_jwt_token() != null) {
            kernel_actor_mono = Mono
                    .fromCallable(() -> kernel_client_port.getActorMe(authentication.raw_jwt_token()))
                    .subscribeOn(reactor.core.scheduler.Schedulers.boundedElastic())
                    .onErrorReturn(Optional.empty());
        } else {
            kernel_actor_mono = Mono.just(Optional.empty());
        }

        return kernel_actor_mono.map(kernel_actor ->
                ResponseEntity.ok(V1Mapper.toUtilisateur(user, platform_id, kernel_actor))
        );
    }

    private ReponseAuthentificationV1 buildAuthResponse(UserAccount user) {
        UUID platform_id = resolvePlatformForUser(user);
        return buildAuthResponse(user, platform_id);
    }

    private ReponseAuthentificationV1 buildAuthResponse(UserAccount user, UUID platform_id) {
        String token = jwt_token_provider.createToken(user.id(), user.role(), platform_id);
        UtilisateurV1 utilisateur = V1Mapper.toUtilisateur(user, platform_id);
        return new ReponseAuthentificationV1(
                utilisateur,
                token,
                jwt_token_provider.tokenExpirationInstant()
        );
    }

    private UUID resolvePlatformForUser(UserAccount user) {
        if (user.role() == UserRole.INDIVIDUAL) {
            return ensure_personal_platform_use_case.ensurePersonalPlatform(user.id()).id();
        }
        if (user.role() == UserRole.DEVELOPER) {
            return v1_platform_context_service.resolvePlatformId(user.id(), user.role(), null);
        }
        return null;
    }
}
