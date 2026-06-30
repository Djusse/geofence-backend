package com.yowyob.geofence.infrastructure.adapter.out.kernel.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.KernelActor;
import lombok.Data;

import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Data Transfer Object representing a Kernel Actor.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Data
public class KernelActorDto {

    @JsonProperty("id")
    private UUID id;

    @JsonProperty("tenantId")
    private UUID tenantId;

    @JsonProperty("actorId")
    private UUID actorId;

    @JsonProperty("governanceStatus")
    private String governanceStatus;

    @JsonProperty("governedByUserId")
    private UUID governedByUserId;

    @JsonProperty("governedAt")
    private Instant governedAt;

    @JsonProperty("governanceReason")
    private String governanceReason;

    @JsonProperty("code")
    private String code;

    @JsonProperty("isIndividual")
    private boolean isIndividual;

    @JsonProperty("isAvailable")
    private boolean isAvailable;

    @JsonProperty("isVerified")
    private boolean isVerified;

    @JsonProperty("isActive")
    private boolean isActive;

    @JsonProperty("type")
    private String type;

    @JsonProperty("role")
    private String role;

    @JsonProperty("qualifications")
    private List<String> qualifications;

    @JsonProperty("paymentMethods")
    private List<String> paymentMethods;

    @JsonProperty("addresses")
    private List<UUID> addresses;

    @JsonProperty("biography")
    private String biography;

    @JsonProperty("deletedAt")
    private Instant deletedAt;

    @JsonProperty("name")
    private String name;

    @JsonProperty("businessId")
    private String businessId;

    @JsonProperty("niu")
    private String niu;

    @JsonProperty("tradeRegistryNumber")
    private String tradeRegistryNumber;

    @JsonProperty("website")
    private String website;

    @JsonProperty("contactPhone")
    private String contactPhone;

    @JsonProperty("privateAddress")
    private String privateAddress;

    @JsonProperty("businessAddress")
    private String businessAddress;

    @JsonProperty("businessProfile")
    private String businessProfile;

    // Attributs supplémentaires
    @JsonProperty("organizationId")
    private UUID organizationId;

    @JsonProperty("firstName")
    private String firstName;

    @JsonProperty("lastName")
    private String lastName;

    @JsonProperty("displayName")
    private String displayName;

    @JsonProperty("phoneNumber")
    private String phoneNumber;

    @JsonProperty("email")
    private String email;

    @JsonProperty("description")
    private String description;

    @JsonProperty("gender")
    private String gender;

    @JsonProperty("photoUri")
    private String photoUri;

    @JsonProperty("photoId")
    private UUID photoId;

    @JsonProperty("nationality")
    private String nationality;

    @JsonProperty("birthDate")
    private String birthDate;

    @JsonProperty("profession")
    private String profession;

    @JsonProperty("contacts")
    private List<UUID> contacts;

    @JsonProperty("createdAt")
    private Instant createdAt;

    @JsonProperty("updatedAt")
    private Instant updatedAt;

    public KernelActor toDomain() {
        return new KernelActor(
                id,
                tenantId,
                actorId,
                governanceStatus,
                governedByUserId,
                governedAt,
                governanceReason,
                code,
                isIndividual,
                isAvailable,
                isVerified,
                isActive,
                type,
                role,
                qualifications,
                paymentMethods,
                addresses,
                biography,
                deletedAt,
                name,
                businessId,
                niu,
                tradeRegistryNumber,
                website,
                contactPhone,
                privateAddress,
                businessAddress,
                businessProfile,
                organizationId,
                firstName,
                lastName,
                displayName,
                phoneNumber,
                email,
                description,
                gender,
                photoUri,
                photoId,
                nationality,
                birthDate,
                profession,
                contacts,
                createdAt,
                updatedAt
        );
    }
}
