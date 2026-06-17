package com.yowyob.geofence.infrastructure.adapter.in.web.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.DeveloperSubscription;
import com.yowyob.geofence.domain.model.IndividualSubscription;
import com.yowyob.geofence.domain.model.Subscription;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

/**
 * DTO representing a subscription response.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-02
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record SubscriptionResponse(
        @JsonProperty("id") UUID id,
        @JsonProperty("user_id") UUID userId,
        @JsonProperty("type") String type,
        @JsonProperty("name") String name,
        @JsonProperty("price_per_month") BigDecimal pricePerMonth,
        @JsonProperty("active") boolean active,
        @JsonProperty("expiration_date") Instant expirationDate,
        @JsonProperty("created_at") Instant createdAt,
        @JsonProperty("updated_at") Instant updatedAt,
        @JsonProperty("max_objects") Integer maxObjects,
        @JsonProperty("max_objects_per_platform") Integer maxObjectsPerPlatform,
        @JsonProperty("max_parameters_per_object") Integer maxParametersPerObject
) {
    public static SubscriptionResponse fromDomain(Subscription domain) {
        if (domain == null) {
            return null;
        }
        if (domain instanceof IndividualSubscription individual) {
            return new SubscriptionResponse(
                    individual.id(),
                    individual.userId(),
                    "INDIVIDUAL",
                    individual.name(),
                    individual.pricePerMonth(),
                    individual.isActive(),
                    individual.expirationDate(),
                    individual.createdAt(),
                    individual.updatedAt(),
                    individual.maxObjects(),
                    null,
                    individual.maxParametersPerObject()
            );
        } else if (domain instanceof DeveloperSubscription developer) {
            return new SubscriptionResponse(
                    developer.id(),
                    developer.userId(),
                    "DEVELOPER",
                    developer.name(),
                    developer.pricePerMonth(),
                    developer.isActive(),
                    developer.expirationDate(),
                    developer.createdAt(),
                    developer.updatedAt(),
                    null,
                    developer.maxObjectsPerPlatform(),
                    developer.maxParametersPerObject()
            );
        }
        throw new IllegalArgumentException("Unknown subscription class: " + domain.getClass().getName());
    }
}
