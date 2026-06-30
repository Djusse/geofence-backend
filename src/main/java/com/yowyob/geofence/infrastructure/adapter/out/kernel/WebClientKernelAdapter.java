package com.yowyob.geofence.infrastructure.adapter.out.kernel;

import com.yowyob.geofence.domain.exception.InvalidCredentialsException;
import com.yowyob.geofence.domain.exception.UserNotFoundException;
import com.yowyob.geofence.domain.model.KernelActor;
import com.yowyob.geofence.domain.model.KernelActorOnboarding;
import com.yowyob.geofence.domain.port.out.KernelClientPort;
import com.yowyob.geofence.infrastructure.adapter.out.kernel.dto.KernelActorDto;
import com.yowyob.geofence.infrastructure.adapter.out.kernel.dto.KernelActorOnboardingDto;
import com.yowyob.geofence.infrastructure.adapter.out.kernel.dto.KernelResponseDto;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatusCode;
import org.springframework.stereotype.Component;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.Optional;

/**
 * Adapter implementing {@link KernelClientPort} using Spring WebClient.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Component
public class WebClientKernelAdapter implements KernelClientPort {

    private final WebClient webClient;

    public WebClientKernelAdapter(@Qualifier("kernelWebClient") WebClient webClient) {
        this.webClient = webClient;
    }

    @Override
    public Optional<KernelActor> getActorMe(String userJwtToken) {
        return webClient.get()
                .uri("/api/actors/me")
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userJwtToken))
                .retrieve()
                .onStatus(HttpStatusCode::is4xxClientError, response -> {
                    if (response.statusCode().value() == 401 || response.statusCode().value() == 403) {
                        return Mono.error(new InvalidCredentialsException("Session Kernel expirée ou accès refusé."));
                    }
                    if (response.statusCode().value() == 404) {
                        return Mono.error(new UserNotFoundException("Acteur non trouvé sur le Kernel."));
                    }
                    return response.bodyToMono(String.class)
                            .flatMap(body -> Mono.error(new RuntimeException("Erreur Kernel (" + response.statusCode().value() + "): " + body)));
                })
                .bodyToMono(new ParameterizedTypeReference<KernelResponseDto<KernelActorDto>>() {})
                .map(response -> Optional.ofNullable(response.getData()).map(KernelActorDto::toDomain))
                .onErrorResume(UserNotFoundException.class, e -> Mono.just(Optional.empty()))
                .block();
    }

    @Override
    public KernelActor updateActorMe(KernelActorOnboarding onboardingRequest, String userJwtToken) {
        KernelActorOnboardingDto bodyDto = KernelActorOnboardingDto.fromDomain(onboardingRequest);
        return webClient.put()
                .uri("/api/actors/me")
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userJwtToken))
                .bodyValue(bodyDto)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException("Échec de la mise à jour de l'acteur (" + response.statusCode().value() + "): " + body))))
                .bodyToMono(new ParameterizedTypeReference<KernelResponseDto<KernelActorDto>>() {})
                .map(response -> {
                    if (response.getData() == null) {
                        throw new RuntimeException("Le Kernel a renvoyé une réponse vide lors de la mise à jour.");
                    }
                    return response.getData().toDomain();
                })
                .block();
    }

    @Override
    public KernelActor onboardActor(KernelActorOnboarding onboardingRequest, String userJwtToken) {
        KernelActorOnboardingDto bodyDto = KernelActorOnboardingDto.fromDomain(onboardingRequest);
        return webClient.post()
                .uri("/api/actors/onboarding")
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userJwtToken))
                .bodyValue(bodyDto)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException("Échec de l'onboarding de l'acteur (" + response.statusCode().value() + "): " + body))))
                .bodyToMono(new ParameterizedTypeReference<KernelResponseDto<KernelActorDto>>() {})
                .map(response -> {
                    if (response.getData() == null) {
                        throw new RuntimeException("Le Kernel a renvoyé une réponse vide lors de l'onboarding.");
                    }
                    return response.getData().toDomain();
                })
                .block();
    }

    @Override
    public KernelActor createActor(KernelActorOnboarding onboardingRequest, String userJwtToken) {
        KernelActorOnboardingDto bodyDto = KernelActorOnboardingDto.fromDomain(onboardingRequest);
        return webClient.post()
                .uri("/api/actors")
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userJwtToken))
                .bodyValue(bodyDto)
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException("Échec de la création de l'acteur (" + response.statusCode().value() + "): " + body))))
                .bodyToMono(new ParameterizedTypeReference<KernelResponseDto<KernelActorDto>>() {})
                .map(response -> {
                    if (response.getData() == null) {
                        throw new RuntimeException("Le Kernel a renvoyé une réponse vide lors de la création de l'acteur.");
                    }
                    return response.getData().toDomain();
                })
                .block();
    }

    @Override
    public KernelActor reactivateActorMe(String userJwtToken) {
        return webClient.post()
                .uri("/api/actors/me/reactivate")
                .header(HttpHeaders.AUTHORIZATION, formatBearerToken(userJwtToken))
                .retrieve()
                .onStatus(HttpStatusCode::isError, response -> response.bodyToMono(String.class)
                        .flatMap(body -> Mono.error(new RuntimeException("Échec de la réactivation de l'acteur (" + response.statusCode().value() + "): " + body))))
                .bodyToMono(new ParameterizedTypeReference<KernelResponseDto<KernelActorDto>>() {})
                .map(response -> {
                    if (response.getData() == null) {
                        throw new RuntimeException("Le Kernel a renvoyé une réponse vide lors de la réactivation.");
                    }
                    return response.getData().toDomain();
                })
                .block();
    }

    private String formatBearerToken(String token) {
        if (token == null) {
            return "";
        }
        String trimmed = token.trim();
        if (trimmed.toLowerCase().startsWith("bearer ")) {
            return trimmed;
        }
        return "Bearer " + trimmed;
    }
}
