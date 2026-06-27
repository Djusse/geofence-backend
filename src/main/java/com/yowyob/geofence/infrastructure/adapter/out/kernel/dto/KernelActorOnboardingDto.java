package com.yowyob.geofence.infrastructure.adapter.out.kernel.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.yowyob.geofence.domain.model.KernelActorOnboarding;
import lombok.Data;

import java.util.List;
import java.util.UUID;

/**
 * Data Transfer Object for sending onboarding and creation requests to the Kernel.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
@Data
public class KernelActorOnboardingDto {

    @JsonProperty("organizationId")
    private UUID organizationId;

    @JsonProperty("firstName")
    private String firstName;

    @JsonProperty("lastName")
    private String lastName;

    @JsonProperty("name")
    private String name;

    @JsonProperty("phoneNumber")
    private String phoneNumber;

    @JsonProperty("email")
    private String email;

    @JsonProperty("description")
    private String description;

    @JsonProperty("type")
    private String type;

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

    @JsonProperty("role")
    private String role;

    @JsonProperty("qualifications")
    private List<String> qualifications;

    @JsonProperty("paymentMethods")
    private List<String> paymentMethods;

    @JsonProperty("addresses")
    private List<UUID> addresses;

    @JsonProperty("contacts")
    private List<UUID> contacts;

    @JsonProperty("biography")
    private String biography;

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

    public static KernelActorOnboardingDto fromDomain(KernelActorOnboarding domain) {
        if (domain == null) {
            return null;
        }
        KernelActorOnboardingDto dto = new KernelActorOnboardingDto();
        dto.setOrganizationId(domain.organizationId());
        dto.setFirstName(domain.firstName());
        dto.setLastName(domain.lastName());
        dto.setName(domain.name());
        dto.setPhoneNumber(domain.phoneNumber());
        dto.setEmail(domain.email());
        dto.setDescription(domain.description());
        dto.setType(domain.type());
        dto.setGender(domain.gender());
        dto.setPhotoUri(domain.photoUri());
        dto.setPhotoId(domain.photoId());
        dto.setNationality(domain.nationality());
        dto.setBirthDate(domain.birthDate());
        dto.setProfession(domain.profession());
        dto.setCode(domain.code());
        dto.setIndividual(domain.isIndividual());
        dto.setAvailable(domain.isAvailable());
        dto.setVerified(domain.isVerified());
        dto.setActive(domain.isActive());
        dto.setRole(domain.role());
        dto.setQualifications(domain.qualifications());
        dto.setPaymentMethods(domain.paymentMethods());
        dto.setAddresses(domain.addresses());
        dto.setContacts(domain.contacts());
        dto.setBiography(domain.biography());
        dto.setBusinessId(domain.businessId());
        dto.setNiu(domain.niu());
        dto.setTradeRegistryNumber(domain.tradeRegistryNumber());
        dto.setWebsite(domain.website());
        dto.setContactPhone(domain.contactPhone());
        dto.setPrivateAddress(domain.privateAddress());
        dto.setBusinessAddress(domain.businessAddress());
        dto.setBusinessProfile(domain.businessProfile());
        return dto;
    }
}
