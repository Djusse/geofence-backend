package com.yowyob.geofence.infrastructure.adapter.in.web.v1.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.yowyob.geofence.application.service.devicemanager.DeviceCollectService;
import com.yowyob.geofence.domain.model.devicemanager.DeviceConnector;
import com.yowyob.geofence.domain.port.out.DeviceManagerPersistencePort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;

import java.util.Map;

/**
 * Entry point given to a manufacturer (webhook) or typed into a sensor able to send its own data.
 * The random token in the address is the credential; the payload keeps the sender's format.
 */
@RestController
@RequestMapping("/v1/capteurs/reception")
public class V1ReceptionCapteursController {

    private final DeviceManagerPersistencePort persistence;
    private final DeviceCollectService collect_service;
    private final ObjectMapper json = new ObjectMapper();

    public V1ReceptionCapteursController(DeviceManagerPersistencePort persistence, DeviceCollectService collect_service) {
        this.persistence = persistence;
        this.collect_service = collect_service;
    }

    @PostMapping("/{jeton}")
    public Mono<ResponseEntity<Map<String, Object>>> receive(@PathVariable String jeton, @RequestBody String body) {
        return Mono.fromCallable(() -> {
            DeviceConnector connector = persistence.findConnectorByReceptionToken(jeton)
                    .filter(c -> c.active() && c.mode() == DeviceConnector.Mode.PUSH)
                    .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Adresse de réception inconnue."));
            Object payload;
            try {
                payload = json.readValue(body, Object.class);
            } catch (JsonProcessingException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le corps de la requête n'est pas du JSON valide.");
            }
            int ingested = collect_service.receive(connector, payload);
            return ResponseEntity.status(HttpStatus.ACCEPTED).body(Map.<String, Object>of("relevesEnregistres", ingested));
        }).subscribeOn(Schedulers.boundedElastic());
    }
}
