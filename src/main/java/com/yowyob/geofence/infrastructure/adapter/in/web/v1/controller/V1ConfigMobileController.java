package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.yowyob.geofence.domain.port.in.ManageMobileConfigTokenUseCase;
import com.yowyob.geofence.domain.port.in.MobileConfigPayload;
import com.yowyob.geofence.infrastructure.adapter.in.web.v1.dto.ConfigMobileV1;
import org.springframework.http.CacheControl;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

/**
 * Public resolution endpoint of the mobile pairing token (L8.2).
 *
 * <p>This route is deliberately <strong>unauthenticated</strong>: the mobile app
 * has no credentials before pairing, and the token itself is the capability
 * (32 random bytes, expiring, revocable). It is declared public in
 * {@code V1AuthenticationWebFilter#isPublicPath}.</p>
 *
 * <p>The response is never cached by intermediaries: a revoked token must stop
 * resolving immediately, and the payload embeds a device API key.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-11-28
 */
@RestController
@RequestMapping("/v1/config-mobile")
public class V1ConfigMobileController {

    private final ManageMobileConfigTokenUseCase manage_mobile_config_token_use_case;

    public V1ConfigMobileController(ManageMobileConfigTokenUseCase manage_mobile_config_token_use_case) {
        this.manage_mobile_config_token_use_case = manage_mobile_config_token_use_case;
    }

    @GetMapping("/{token}")
    public Mono<ResponseEntity<ConfigMobileV1>> resolve(@PathVariable String token) {
        return Mono.fromCallable(() -> {
            MobileConfigPayload payload = manage_mobile_config_token_use_case.resolvePayload(token);
            return ResponseEntity.ok()
                    .cacheControl(CacheControl.noStore().mustRevalidate())
                    .header("Pragma", "no-cache")
                    .header("X-Content-Type-Options", "nosniff")
                    .body(ConfigMobileV1.fromDomain(payload));
        });
    }
}
