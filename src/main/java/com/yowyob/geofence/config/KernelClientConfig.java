package com.yowyob.geofence.config;

import io.netty.channel.ChannelOption;
import io.netty.handler.timeout.ReadTimeoutHandler;
import io.netty.handler.timeout.WriteTimeoutHandler;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.reactive.ReactorClientHttpConnector;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.netty.http.client.HttpClient;

import java.time.Duration;
import java.util.concurrent.TimeUnit;

/**
 * Configuration for HTTP Client beans pointing to the Kernel API.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Configuration
@EnableConfigurationProperties(KernelProperties.class)
public class KernelClientConfig {

    @Bean
    public WebClient kernelWebClient(KernelProperties properties) {
        HttpClient httpClient = HttpClient.create()
                .option(ChannelOption.CONNECT_TIMEOUT_MILLIS, properties.getTimeoutSeconds() * 1000)
                .responseTimeout(Duration.ofSeconds(properties.getTimeoutSeconds()))
                .doOnConnected(connection -> connection
                        .addHandlerLast(new ReadTimeoutHandler(properties.getTimeoutSeconds(), TimeUnit.SECONDS))
                        .addHandlerLast(new WriteTimeoutHandler(properties.getTimeoutSeconds(), TimeUnit.SECONDS)));

        WebClient.Builder builder = WebClient.builder()
                .baseUrl(properties.getBaseUrl())
                .clientConnector(new ReactorClientHttpConnector(httpClient));

        if (properties.getClientId() != null && !properties.getClientId().isBlank()) {
            builder.defaultHeader("X-Client-Id", properties.getClientId());
        }
        if (properties.getApiKey() != null && !properties.getApiKey().isBlank()) {
            builder.defaultHeader("X-Api-Key", properties.getApiKey());
        }
        if (properties.getTenantId() != null && !properties.getTenantId().isBlank()) {
            builder.defaultHeader("X-Tenant-Id", properties.getTenantId());
        }

        return builder.build();
    }
}
