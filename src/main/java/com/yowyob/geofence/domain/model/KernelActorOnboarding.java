package com.yowyob.geofence.domain.model;

import java.util.List;
import java.util.UUID;

/**
 * Domain model containing onboarding and registration details to be sent to the Kernel API.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public final class KernelActorOnboarding {

    private final UUID organizationId;
    private final String firstName;
    private final String lastName;
    private final String name;
    private final String phoneNumber;
    private final String email;
    private final String description;
    private final String type;
    private final String gender;
    private final String photoUri;
    private final UUID photoId;
    private final String nationality;
    private final String birthDate;
    private final String profession;
    
    // Attributs pour onboarding
    private final String code;
    private final boolean isIndividual;
    private final boolean isAvailable;
    private final boolean isVerified;
    private final boolean isActive;
    private final String role;
    private final List<String> qualifications;
    private final List<String> paymentMethods;
    private final List<UUID> addresses;
    private final List<UUID> contacts;
    private final String biography;
    private final String businessId;
    private final String niu;
    private final String tradeRegistryNumber;
    private final String website;
    private final String contactPhone;
    private final String privateAddress;
    private final String businessAddress;
    private final String businessProfile;

    public KernelActorOnboarding(
            UUID organizationId,
            String firstName,
            String lastName,
            String name,
            String phoneNumber,
            String email,
            String description,
            String type,
            String gender,
            String photoUri,
            UUID photoId,
            String nationality,
            String birthDate,
            String profession,
            String code,
            boolean isIndividual,
            boolean isAvailable,
            boolean isVerified,
            boolean isActive,
            String role,
            List<String> qualifications,
            List<String> paymentMethods,
            List<UUID> addresses,
            List<UUID> contacts,
            String biography,
            String businessId,
            String niu,
            String tradeRegistryNumber,
            String website,
            String contactPhone,
            String privateAddress,
            String businessAddress,
            String businessProfile
    ) {
        this.organizationId = organizationId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.name = name;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.description = description;
        this.type = type;
        this.gender = gender;
        this.photoUri = photoUri;
        this.photoId = photoId;
        this.nationality = nationality;
        this.birthDate = birthDate;
        this.profession = profession;
        this.code = code;
        this.isIndividual = isIndividual;
        this.isAvailable = isAvailable;
        this.isVerified = isVerified;
        this.isActive = isActive;
        this.role = role;
        this.qualifications = qualifications;
        this.paymentMethods = paymentMethods;
        this.addresses = addresses;
        this.contacts = contacts;
        this.biography = biography;
        this.businessId = businessId;
        this.niu = niu;
        this.tradeRegistryNumber = tradeRegistryNumber;
        this.website = website;
        this.contactPhone = contactPhone;
        this.privateAddress = privateAddress;
        this.businessAddress = businessAddress;
        this.businessProfile = businessProfile;
    }

    public UUID organizationId() {
        return organizationId;
    }

    public String firstName() {
        return firstName;
    }

    public String lastName() {
        return lastName;
    }

    public String name() {
        return name;
    }

    public String phoneNumber() {
        return phoneNumber;
    }

    public String email() {
        return email;
    }

    public String description() {
        return description;
    }

    public String type() {
        return type;
    }

    public String gender() {
        return gender;
    }

    public String photoUri() {
        return photoUri;
    }

    public UUID photoId() {
        return photoId;
    }

    public String nationality() {
        return nationality;
    }

    public String birthDate() {
        return birthDate;
    }

    public String profession() {
        return profession;
    }

    public String code() {
        return code;
    }

    public boolean isIndividual() {
        return isIndividual;
    }

    public boolean isAvailable() {
        return isAvailable;
    }

    public boolean isVerified() {
        return isVerified;
    }

    public boolean isActive() {
        return isActive;
    }

    public String role() {
        return role;
    }

    public List<String> qualifications() {
        return qualifications;
    }

    public List<String> paymentMethods() {
        return paymentMethods;
    }

    public List<UUID> addresses() {
        return addresses;
    }

    public List<UUID> contacts() {
        return contacts;
    }

    public String biography() {
        return biography;
    }

    public String businessId() {
        return businessId;
    }

    public String niu() {
        return niu;
    }

    public String tradeRegistryNumber() {
        return tradeRegistryNumber;
    }

    public String website() {
        return website;
    }

    public String contactPhone() {
        return contactPhone;
    }

    public String privateAddress() {
        return privateAddress;
    }

    public String businessAddress() {
        return businessAddress;
    }

    public String businessProfile() {
        return businessProfile;
    }
}
