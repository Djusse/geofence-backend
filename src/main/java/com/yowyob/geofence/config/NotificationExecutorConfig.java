package com.yowyob.geofence.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.util.concurrent.Executor;

/**
 * Dedicated executor used to deliver alert notifications (webhook + email fallback) outside of
 * the measurement ingestion request thread.
 *
 * <p>Before this configuration the webhook HTTP call — including its retries and backoff sleeps —
 * ran synchronously inside {@code POST /v1/mesures}: a healthy receiver cost ~1.7 s and a failing
 * one ~11 s, matching the FleetMan report (P7). Dispatching on a bounded pool keeps the ingestion
 * endpoint responsive while preserving at-least-once delivery.</p>
 *
 * @author Yowyob Geofence Team
 * @since 2026-12-10
 */
@Configuration
public class NotificationExecutorConfig {

    public static final String NOTIFICATION_EXECUTOR = "notificationExecutor";

    @Bean(name = NOTIFICATION_EXECUTOR)
    public Executor notificationExecutor() {
        ThreadPoolTaskExecutor executor = new ThreadPoolTaskExecutor();
        executor.setCorePoolSize(2);
        executor.setMaxPoolSize(8);
        executor.setQueueCapacity(500);
        executor.setThreadNamePrefix("notification-");
        // Do not lose alerts on shutdown: finish in-flight deliveries and drain the queue.
        executor.setWaitForTasksToCompleteOnShutdown(true);
        executor.setAwaitTerminationSeconds(20);
        executor.setRejectedExecutionHandler(new java.util.concurrent.ThreadPoolExecutor.CallerRunsPolicy());
        executor.initialize();
        return executor;
    }
}
