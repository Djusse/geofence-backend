package com.yowyob.geofence.domain.model;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

/**
 * Domain model representing an Actor from the external Kernel system.
 *
 * @author Yowyob Geofence Team
 * @since 2026-06-27
 */
public final class KernelActor {

    private final UUID id;
    private final UUID tenantId;
    private final UUID actorId;
    private final String governanceStatus;
    private final UUID governedByUserId;
    private final Instant governedAt;
    private final String governanceReason;
    private final String code;
    private final boolean isIndividual;
    private final boolean isAvailable;
    private final boolean isVerified;
    private final boolean isActive;
    private final String type;
    private final String role;
    private final List<String> qualifications;
    private final List<String> paymentMethods;
    private final List<UUID> addresses;
    private final String biography;
    private final Instant deletedAt;
    private final String name;
    private final String businessId;
    private final String niu;
    private final String tradeRegistryNumber;
    private final String website;
    private final String contactPhone;
    private final String privateAddress;
    private final String businessAddress;
    private final String businessProfile;
    
    // Attributs additionnels (provenant de POST /api/actors)
    private final UUID organizationId;
    private final String firstName;
    private final String lastName;
    private final String displayName;
    private final String phoneNumber;
    private final String email;
    private final String description;
    private final String gender;
    private final String photoUri;
    private final UUID photoId;
    private final String nationality;
    private final String birthDate;
    private final String profession;
    private final List<UUID> contacts;
    private final Instant createdAt;
    private final Instant updatedAt;

    public KernelActor(
            UUID id,
            UUID tenantId,
            UUID actorId,
            String governanceStatus,
            UUID governedByUserId,
            Instant governedAt,
            String governanceReason,
            String code,
            boolean isIndividual,
            boolean isAvailable,
            boolean isVerified,
            boolean isActive,
            String type,
            String role,
            List<String> qualifications,
            List<String> paymentMethods,
            List<UUID> addresses,
            String biography,
            Instant deletedAt,
            String name,
            String businessId,
            String niu,
            String tradeRegistryNumber,
            String website,
            String contactPhone,
            String privateAddress,
            String businessAddress,
            String businessProfile,
            UUID organizationId,
            String firstName,
            String lastName,
            String displayName,
            String phoneNumber,
            String email,
            String description,
            String gender,
            String photoUri,
            UUID photoId,
            String nationality,
            String birthDate,
            String profession,
            List<UUID> contacts,
            Instant createdAt,
            Instant updatedAt
    ) {
        this.id = id;
        this.tenantId = tenantId;
        this.actorId = actorId;
        this.governanceStatus = governanceStatus;
        this.governedByUserId = governedByUserId;
        this.governedAt = governedAt;
        this.governanceReason = governanceReason;
        this.code = code;
        this.isIndividual = isIndividual;
        this.isAvailable = isAvailable;
        this.isVerified = isVerified;
        this.isActive = isActive;
        this.type = type;
        this.role = role;
        this.qualifications = qualifications;
        this.paymentMethods = paymentMethods;
        this.addresses = addresses;
        this.biography = biography;
        this.deletedAt = deletedAt;
        this.name = name;
        this.businessId = businessId;
        this.niu = niu;
        this.tradeRegistryNumber = tradeRegistryNumber;
        this.website = website;
        this.contactPhone = contactPhone;
        this.privateAddress = privateAddress;
        this.businessAddress = businessAddress;
        this.businessProfile = businessProfile;
        this.organizationId = organizationId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.displayName = displayName;
        this.phoneNumber = phoneNumber;
        this.email = email;
        this.description = description;
        this.gender = gender;
        this.photoUri = photoUri;
        this.photoId = photoId;
        this.nationality = nationality;
        this.birthDate = birthDate;
        this.profession = profession;
        this.contacts = contacts;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public UUID id() {
        return id;
    }

    public UUID tenantId() {
        return tenantId;
    }

    public UUID actorId() {
        return actorId;
    }

    public String governanceStatus() {
        return governanceStatus;
    }

    public UUID governedByUserId() {
        return governedByUserId;
    }

    public Instant governedAt() {
        return governedAt;
    }

    public String governanceReason() {
        return governanceReason;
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

    public String type() {
        return type;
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

    public String biography() {
        return biography;
    }

    public Instant deletedAt() {
        return deletedAt;
    }

    public String name() {
        return name;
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

    public UUID organizationId() {
        return organizationId;
    }

    public String firstName() {
        return firstName;
    }

    public String lastName() {
        return lastName;
    }

    public String displayName() {
        return displayName;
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

    public List<UUID> contacts() {
        return contacts;
    }

    public Instant createdAt() {
        return createdAt;
    }

    public Instant updatedAt() {
        return updatedAt;
    }
}
