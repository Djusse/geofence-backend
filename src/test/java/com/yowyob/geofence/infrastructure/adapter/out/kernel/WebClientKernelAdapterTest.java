package com.yowyob.geofence.infrastructure.adapter.out.kernel;

import com.yowyob.geofence.domain.model.KernelActor;
import com.yowyob.geofence.domain.model.KernelActorOnboarding;
import com.yowyob.geofence.domain.model.UserRole;
import com.yowyob.geofence.infrastructure.adapter.out.kernel.dto.KernelActorDto;
import com.yowyob.geofence.infrastructure.adapter.out.kernel.dto.KernelResponseDto;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/**
 * Unit test for {@link WebClientKernelAdapter}.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
class WebClientKernelAdapterTest {

    private WebClient webClient;
    private WebClient.RequestHeadersUriSpec requestHeadersUriSpec;
    private WebClient.RequestHeadersSpec requestHeadersSpec;
    private WebClient.RequestBodyUriSpec requestBodyUriSpec;
    private WebClient.RequestBodySpec requestBodySpec;
    private WebClient.ResponseSpec responseSpec;
    private WebClientKernelAdapter adapter;

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        webClient = mock(WebClient.class);
        requestHeadersUriSpec = mock(WebClient.RequestHeadersUriSpec.class);
        requestHeadersSpec = mock(WebClient.RequestHeadersSpec.class);
        requestBodyUriSpec = mock(WebClient.RequestBodyUriSpec.class);
        requestBodySpec = mock(WebClient.RequestBodySpec.class);
        responseSpec = mock(WebClient.ResponseSpec.class);

        adapter = new WebClientKernelAdapter(webClient);
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldGetActorMeSuccessfully() {
        UUID actorId = UUID.randomUUID();
        KernelActorDto dto = new KernelActorDto();
        dto.setId(actorId);
        dto.setEmail("actor@example.com");
        dto.setRole("DEVELOPER");
        dto.setIndividual(true);

        KernelResponseDto<KernelActorDto> responseDto = new KernelResponseDto<>();
        responseDto.setSuccess(true);
        responseDto.setData(dto);

        when(webClient.get()).thenReturn(requestHeadersUriSpec);
        when(requestHeadersUriSpec.uri(anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.header(eq(HttpHeaders.AUTHORIZATION), anyString())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(any(ParameterizedTypeReference.class))).thenReturn(Mono.just(responseDto));

        Optional<KernelActor> result = adapter.getActorMe("token");

        assertThat(result).isPresent();
        assertThat(result.get().id()).isEqualTo(actorId);
        assertThat(result.get().email()).isEqualTo("actor@example.com");
    }

    @Test
    @SuppressWarnings("unchecked")
    void shouldCreateActorSuccessfully() {
        UUID actorId = UUID.randomUUID();
        KernelActorDto dto = new KernelActorDto();
        dto.setId(actorId);
        dto.setEmail("new@example.com");
        dto.setRole("INDIVIDUAL");

        KernelResponseDto<KernelActorDto> responseDto = new KernelResponseDto<>();
        responseDto.setSuccess(true);
        responseDto.setData(dto);

        KernelActorOnboarding onboarding = new KernelActorOnboarding(
                null, "First", "Last", "First Last", null, "new@example.com",
                null, "USER", null, null, null, null, null, null, null,
                true, true, false, true, "INDIVIDUAL", List.of(), List.of(),
                List.of(), List.of(), null, null, null, null, null, null,
                null, null, null
        );

        when(webClient.post()).thenReturn(requestBodyUriSpec);
        when(requestBodyUriSpec.uri(anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.header(eq(HttpHeaders.AUTHORIZATION), anyString())).thenReturn(requestBodySpec);
        when(requestBodySpec.bodyValue(any())).thenReturn(requestHeadersSpec);
        when(requestHeadersSpec.retrieve()).thenReturn(responseSpec);
        when(responseSpec.onStatus(any(), any())).thenReturn(responseSpec);
        when(responseSpec.bodyToMono(any(ParameterizedTypeReference.class))).thenReturn(Mono.just(responseDto));

        KernelActor result = adapter.createActor(onboarding, "token");

        assertThat(result).isNotNull();
        assertThat(result.id()).isEqualTo(actorId);
        assertThat(result.email()).isEqualTo("new@example.com");
    }
}
