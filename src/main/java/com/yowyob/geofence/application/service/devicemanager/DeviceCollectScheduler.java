package com.yowyob.geofence.application.service.devicemanager;

import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import jakarta.annotation.PreDestroy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Starts the readings that are due. They run apart, so a slow manufacturer delays nobody else. */
@Component
public class DeviceCollectScheduler {

    private static final Logger log = LoggerFactory.getLogger(DeviceCollectScheduler.class);

    private final DeviceManagerPersistencePort persistence;
    private final DeviceCollectService collect_service;
    private final DeviceManagerProperties properties;
    private final ExecutorService executor = Executors.newFixedThreadPool(4,
            Thread.ofPlatform().name("sensor-reading-", 0).daemon(true).factory());

    public DeviceCollectScheduler(
            DeviceManagerPersistencePort persistence,
            DeviceCollectService collect_service,
            DeviceManagerProperties properties
    ) {
        this.persistence = persistence;
        this.collect_service = collect_service;
        this.properties = properties;
    }

    private final Set<UUID> submitted = ConcurrentHashMap.newKeySet();

    @Scheduled(fixedDelayString = "${geofence.device-manager.tick-ms:10000}")
    public void startDueReadings() {
        if (!properties.pollingEnabled()) {
            return;
        }
        for (UUID connector_id : persistence.findConnectorsToPoll(Instant.now())) {
            if (!submitted.add(connector_id)) {
                continue;
            }
            executor.execute(() -> {
                try {
                    collect_service.collect(connector_id);
                } catch (RuntimeException e) {
                    log.error("Sensor reading failed for connector {}", connector_id, e);
                } finally {
                    submitted.remove(connector_id);
                }
            });
        }
    }

    @PreDestroy
    void stop() {
        executor.shutdownNow();
    }
}
